const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

function validWatchlistPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    tmdbId: 27205,
    mediaType: "movie",
    title: "Inception",
    posterPath: "/oYuLEt3zVCKq57qu2F8dT7NIa6f.jpg",
    backdropPath: "/8ZTVqvKDQ8emSGUEMjsS4yHAwrp.jpg",
    voteAverage: 8.4,
    releaseYear: "2010",
    overview: "Cobb, a skilled thief who commits corporate espionage by infiltrating the subconscious of his targets.",
    genreLabel: "Sci-Fi • Action",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validHistoryPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    tmdbId: 1399,
    mediaType: "tv",
    title: "Game of Thrones",
    posterPath: "/1XS1oqL89opfnbLl8WnZY1O1uJx.jpg",
    backdropPath: "/zZqpAXxVSBtxV9qPBcscfXBcL2w.jpg",
    voteAverage: 8.5,
    releaseYear: "2011",
    seasonNumber: 1,
    episodeNumber: 3,
    episodeTitle: "Lord Snow",
    progressPercent: 42,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write watchlist or watchHistory", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("watchlist")
      .doc("movie_27205")
      .set(validWatchlistPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("watchHistory").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("watchHistory")
      .doc("tv_1399")
      .set(validHistoryPayload(ALICE_UID))
  );
});

test("Owner can create, list, update, and delete watchlist items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("watchlist")
    .doc("movie_27205");

  await assertSucceeds(docRef.set(validWatchlistPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );
  await assertSucceeds(
    docRef.update({
      title: "Inception (IMAX)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(docRef.delete());
});

test("Owner can create, list, and partially update watchHistory items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("watchHistory")
    .doc("tv_1399");

  await assertSucceeds(docRef.set(validHistoryPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchHistory").get()
  );
  await assertSucceeds(
    docRef.update({
      seasonNumber: 1,
      episodeNumber: 4,
      episodeTitle: "Cripples, Bastards, and Broken Things",
      progressPercent: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user access to watchlist and watchHistory is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("watchlist")
      .doc("movie_27205")
      .set(validWatchlistPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("watchlist").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("watchlist")
      .doc("movie_27205")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("watchlist")
      .doc("movie_27205")
      .delete()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("watchlist")
      .doc("movie_27205")
      .set(validWatchlistPayload(BOB_UID))
  );
});

test("Rejects ghost fields, immutable field mutation, invalid bounds, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const watchlistCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("watchlist");

  // Reject ghost `id` field
  await assertFails(
    watchlistCol
      .doc("movie_27205")
      .set(validWatchlistPayload(ALICE_UID, { id: "movie_27205" }))
  );

  // Reject invalid mediaType
  await assertFails(
    watchlistCol
      .doc("movie_27205")
      .set(validWatchlistPayload(ALICE_UID, { mediaType: "anime" }))
  );

  // Reject future timestamp
  await assertFails(
    watchlistCol
      .doc("movie_27205")
      .set(
        validWatchlistPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Create valid doc, then attempt immutable field mutation
  await assertSucceeds(
    watchlistCol.doc("movie_27205").set(validWatchlistPayload(ALICE_UID))
  );
  await assertFails(
    watchlistCol.doc("movie_27205").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    watchlistCol.doc("movie_27205").update({
      tmdbId: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
