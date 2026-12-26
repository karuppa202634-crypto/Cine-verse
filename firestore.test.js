const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_cinema_1";
const BOB_UID = "bob_cinema_2";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write watchlist or chatMessages", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(db.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("chatMessages").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("watchlist").doc("550").set({
      userId: ALICE_UID,
      tmdbId: 550,
      title: "Fight Club",
      originalLanguage: "en",
      voteAverage: 8.4,
      listCategory: "WATCH_LATER",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update category, list, and delete watchlist item", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("157336");

  // Matches Kotlin WatchlistRepository payload (NO @DocumentId `id` key)
  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      tmdbId: 157336,
      title: "Interstellar",
      posterPath: "/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg",
      backdropPath: "/rAiYTfKGqDCRIIqo664sY9XZIvQ.jpg",
      releaseDate: "2014-11-05",
      originalLanguage: "en",
      voteAverage: 8.4,
      genreSummary: "Adventure, Drama, Science Fiction",
      listCategory: "WATCH_LATER",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );

  // Partial update changing category only
  await assertSucceeds(
    docRef.update({
      listCategory: "BOTH",
      updatedAt: updated,
    })
  );

  // Reject ghost field
  await assertFails(
    docRef.update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    docRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject mutating immutable tmdbId
  await assertFails(
    docRef.update({
      tmdbId: 999,
      updatedAt: updated,
    })
  );

  await assertSucceeds(docRef.delete());
});

test("Rejects invalid watchlist payloads, future timestamps, and extra id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const future = new Date(Date.now() + 120000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("watchlist");

  await assertFails(
    col.doc("101").set({
      id: "101",
      userId: ALICE_UID,
      tmdbId: 101,
      title: "Bad ID Field",
      originalLanguage: "ta",
      voteAverage: 7.5,
      listCategory: "FAVORITE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    col.doc("102").set({
      userId: ALICE_UID,
      tmdbId: 102,
      title: "Future TS",
      originalLanguage: "ta",
      voteAverage: 7.5,
      listCategory: "FAVORITE",
      createdAt: future,
      updatedAt: future,
    })
  );

  await assertFails(
    col.doc("103").set({
      userId: ALICE_UID,
      tmdbId: 103,
      title: "Bad Category",
      originalLanguage: "en",
      voteAverage: 8.0,
      listCategory: "UNKNOWN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    col.doc("104").set({
      userId: BOB_UID,
      tmdbId: 104,
      title: "Spoofed Owner",
      originalLanguage: "hi",
      voteAverage: 8.0,
      listCategory: "WATCH_LATER",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation blocks reading, modifying, or deleting another user's records", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).collection("watchlist").doc("999").set({
      userId: BOB_UID,
      tmdbId: 999,
      title: "Bob Movie",
      originalLanguage: "ko",
      voteAverage: 8.9,
      listCategory: "FAVORITE",
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.collection("users").doc(BOB_UID).collection("chatMessages").doc("msg_1").set({
      userId: BOB_UID,
      role: "user",
      text: "Recommend a Korean thriller",
      sequence: 1,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("watchlist").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("watchlist").doc("999").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("watchlist").doc("999").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("chatMessages").get());
});

test("Chat messages are append-only, ordered by sequence, readable and deletable by owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages");

  await assertSucceeds(
    col.doc("msg_001").set({
      userId: ALICE_UID,
      role: "user",
      text: "Best Tamil thriller movies?",
      sequence: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    col.doc("msg_002").set({
      userId: ALICE_UID,
      role: "model",
      text: "Here are acclaimed Tamil thrillers without spoilers.",
      sequence: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(col.orderBy("sequence").get());
  await assertFails(col.doc("msg_001").update({ text: "Tampered" }));
  await assertSucceeds(col.doc("msg_001").delete());
});
