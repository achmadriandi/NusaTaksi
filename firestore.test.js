const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_driver_01";
const BOB_UID = "bob_driver_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    driverName: "Andi Pratama",
    balance: 150000,
    totalEarnings: 150000,
    totalTrips: 3,
    ratingSum: 14.8,
    ratingCount: 3,
    activeVehicleId: "lcgc_brio",
    fuelLevel: 90,
    gameHour: 17,
    gameMinute: 30,
    weatherType: "HUJAN_RINGAN",
    createdAt: now,
    updatedAt: now,
  };
}

function validVehiclePayload(uid, vehicleKey, now) {
  return {
    userId: uid,
    vehicleKey,
    unlocked: true,
    engineLevel: 1,
    handlingLevel: 1,
    efficiencyLevel: 1,
    gpsLevel: 1,
    paintColorHex: "#10B981",
    rimStyle: "STANDAR",
    roofAccessory: "TAXI_LAMP",
    headlightColor: "LED_WHITE",
    plateNumber: "B 1428 NTK",
    createdAt: now,
    updatedAt: now,
  };
}

function validTripPayload(uid, now) {
  return {
    userId: uid,
    passengerName: "Siti Rahma",
    pickupName: "Stasiun Gambir",
    dropoffName: "Bundaran HI",
    vehicleKey: "lcgc_brio",
    distanceMeters: 4200,
    baseFare: 24000,
    weatherBonus: 6000,
    tipAmount: 5000,
    totalFare: 35000,
    rating: 5.0,
    weatherAtTrip: "HUJAN_DERAS",
    timePhase: "SENJA",
    createdAt: now,
  };
}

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

test("Unauthenticated user cannot read or write any NusaTaksi collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("vehicles").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("trips").get());
});

test("Driver profile: owner create, partial update, shadow field & cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Partial update of wallet & clock succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 185000,
      totalEarnings: 185000,
      totalTrips: 4,
      gameHour: 18,
      gameMinute: 15,
      weatherType: "BADAI",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost/shadow field on create or update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 200000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({
    balance: 0,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Fleet vehicles: owner create, upgrade & customization update, invalid level/hex denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("lcgc_brio")
      .set(validVehiclePayload(ALICE_UID, "lcgc_brio", created))
  );

  // Valid upgrade & livery customization
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("lcgc_brio").update({
      engineLevel: 3,
      paintColorHex: "#F59E0B",
      rimStyle: "GOLD",
      roofAccessory: "LED_BAR",
      plateNumber: "B 777 WIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-bounds engineLevel (> 5)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("lcgc_brio").update({
      engineLevel: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid hex color
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("lcgc_brio").update({
      paintColorHex: "NOT_A_HEX",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mismatched vehicleKey vs doc ID
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("ev_ioniq")
      .set(validVehiclePayload(ALICE_UID, "lcgc_brio", created))
  );

  // Subcollection list query succeeds for owner, fails for Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vehicles").get()
  );
});

test("Trip logs: owner create & query succeed, immutable update denied, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_001")
      .set(validTripPayload(ALICE_UID, created))
  );

  // Reject @DocumentId `id` inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_002")
      .set({ ...validTripPayload(ALICE_UID, created), id: "trip_002" })
  );

  // Trips are immutable once recorded
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_001")
      .update({ totalFare: 9999999 })
  );

  // Owner list query succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").orderBy("createdAt", "desc").limit(25).get()
  );

  // Bob cannot list or delete Alice's trips
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("trips").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_001").delete());
});
