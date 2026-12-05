const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_quran_123";
const BOB_UID = "bob_quran_456";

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

test("Unauthenticated user cannot read or write favorites or preferences", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("alafasy_1_SINDHI")
      .set({
        userId: ALICE_UID,
        reciterId: "alafasy",
        reciterName: "مشاري راشد العفاسي",
        surahNumber: 1,
        surahName: "سورة الفاتحة",
        translationLanguage: "SINDHI",
        audioUrl: "https://server8.mp3quran.net/afs/001.mp3",
        createdAt: past,
      })
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .get()
  );
});

test("Owner can create, list, get, update, and delete favorite recitations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const favRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("favorites")
    .doc("alafasy_55_SINDHI");

  // Create favorite (exact Kotlin payload, no @DocumentId 'id')
  await assertSucceeds(
    favRef.set({
      userId: ALICE_UID,
      reciterId: "alafasy",
      reciterName: "مشاري راشد العفاسي",
      surahNumber: 55,
      surahName: "سورة الرحمن",
      translationLanguage: "SINDHI",
      audioUrl: "https://server8.mp3quran.net/afs/055.mp3",
      createdAt: past,
    })
  );

  // List & Get
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertSucceeds(favRef.get());

  // Allowed partial update
  await assertSucceeds(
    favRef.update({
      reciterName: "قاري مشاري راشد العفاسي",
    })
  );

  // Delete
  await assertSucceeds(favRef.delete());
});

test("Rejects invalid favorite payloads, @DocumentId id injection, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const favCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("favorites");

  // Injecting @DocumentId 'id' field must fail
  await assertFails(
    favCol.doc("alafasy_1_NONE").set({
      id: "alafasy_1_NONE",
      userId: ALICE_UID,
      reciterId: "alafasy",
      reciterName: "مشاري العفاسي",
      surahNumber: 1,
      surahName: "سورة الفاتحة",
      translationLanguage: "NONE",
      audioUrl: "https://server8.mp3quran.net/afs/001.mp3",
      createdAt: past,
    })
  );

  // Invalid surahNumber (>114) must fail
  await assertFails(
    favCol.doc("alafasy_115_NONE").set({
      userId: ALICE_UID,
      reciterId: "alafasy",
      reciterName: "مشاري العفاسي",
      surahNumber: 115,
      surahName: "Invalid",
      translationLanguage: "NONE",
      audioUrl: "https://server8.mp3quran.net/afs/115.mp3",
      createdAt: past,
    })
  );

  // Invalid translationLanguage must fail
  await assertFails(
    favCol.doc("alafasy_1_FRENCH").set({
      userId: ALICE_UID,
      reciterId: "alafasy",
      reciterName: "مشاري العفاسي",
      surahNumber: 1,
      surahName: "سورة الفاتحة",
      translationLanguage: "FRENCH",
      audioUrl: "https://server8.mp3quran.net/afs/001.mp3",
      createdAt: past,
    })
  );

  // Future timestamp must fail
  await assertFails(
    favCol.doc("alafasy_1_URDU").set({
      userId: ALICE_UID,
      reciterId: "alafasy",
      reciterName: "مشاري العفاسي",
      surahNumber: 1,
      surahName: "سورة الفاتحة",
      translationLanguage: "URDU",
      audioUrl: "https://server8.mp3quran.net/afs/001.mp3",
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can create and update preferences; rejects invalid font sizes and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const prefRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("preferences")
    .doc("settings");

  await assertSucceeds(
    prefRef.set({
      userId: ALICE_UID,
      readerFontSizeSp: 30,
      preferredLanguage: "SINDHI",
      lastReciterId: "alafasy",
      lastSurahNumber: 36,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid partial update
  await assertSucceeds(
    prefRef.update({
      readerFontSizeSp: 38,
      preferredLanguage: "URDU",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    prefRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Out-of-bounds font size (> 48) must fail
  await assertFails(
    prefRef.update({
      readerFontSizeSp: 72,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field must fail
  await assertFails(
    prefRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation prevents Bob from reading or writing Alice's favorites and preferences", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("alafasy_1_SINDHI")
      .set({
        userId: ALICE_UID,
        reciterId: "alafasy",
        reciterName: "مشاري العفاسي",
        surahNumber: 1,
        surahName: "سورة الفاتحة",
        translationLanguage: "SINDHI",
        audioUrl: "https://server8.mp3quran.net/afs/001.mp3",
        createdAt: past,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("alafasy_1_SINDHI")
      .delete()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .set({
        userId: BOB_UID,
        readerFontSizeSp: 28,
        preferredLanguage: "SINDHI",
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Owner can create, update resume position, list, and delete bookmarks; rejects invalid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const resumeRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("bookmarks")
    .doc("current_position");
  const savedRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("bookmarks")
    .doc("ayah_2_255");

  // Unauthenticated cannot read or write bookmarks
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );

  // Create RESUME bookmark mirroring Kotlin saveResumeBookmark
  await assertSucceeds(
    resumeRef.set({
      userId: ALICE_UID,
      surahNumber: 2,
      surahName: "سورة البقرة",
      ayahNumber: 255,
      ayahSnippet: "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
      reciterId: "afs",
      reciterName: "مشاري راشد العفاسي",
      translationLanguage: "SINDHI",
      bookmarkType: "RESUME",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update of RESUME bookmark position
  await assertSucceeds(
    resumeRef.update({
      surahNumber: 36,
      surahName: "سورة يس",
      ayahNumber: 12,
      ayahSnippet: "إِنَّا نَحْنُ نُحْيِي الْمَوْتَىٰ",
      reciterId: "afs",
      reciterName: "مشاري راشد العفاسي",
      translationLanguage: "URDU",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create SAVED Ayah bookmark mirroring Kotlin toggleAyahBookmark
  await assertSucceeds(
    savedRef.set({
      userId: ALICE_UID,
      surahNumber: 2,
      surahName: "سورة البقرة",
      ayahNumber: 255,
      ayahSnippet: "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
      reciterId: "afs",
      reciterName: "مشاري راشد العفاسي",
      translationLanguage: "SINDHI",
      bookmarkType: "SAVED",
      createdAt: past,
      updatedAt: past,
    })
  );

  // List & Get
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertSucceeds(savedRef.get());

  // Reject tampering immutable bookmarkType or createdAt
  await assertFails(
    resumeRef.update({
      bookmarkType: "SAVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    resumeRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-bounds ayahNumber (> 286) and @DocumentId id injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("ayah_2_999").set({
      userId: ALICE_UID,
      surahNumber: 2,
      surahName: "سورة البقرة",
      ayahNumber: 999,
      ayahSnippet: "Invalid",
      reciterId: "afs",
      reciterName: "مشاري راشد العفاسي",
      translationLanguage: "SINDHI",
      bookmarkType: "SAVED",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("ayah_1_1").set({
      id: "ayah_1_1",
      userId: ALICE_UID,
      surahNumber: 1,
      surahName: "سورة الفاتحة",
      ayahNumber: 1,
      ayahSnippet: "بِسْمِ اللَّهِ",
      reciterId: "afs",
      reciterName: "مشاري راشد العفاسي",
      translationLanguage: "SINDHI",
      bookmarkType: "SAVED",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user isolation
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("ayah_2_255").delete()
  );

  // Owner delete
  await assertSucceeds(savedRef.delete());
});

