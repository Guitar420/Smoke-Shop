const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_1";
const ADMIN_EMAIL = "the.real.guitar420@gmail.com";
const EMP_A_UID = "emp_jordan_uid";
const EMP_A_EMAIL = "jordan@gmail.com";
const EMP_B_UID = "emp_sam_uid";
const EMP_B_EMAIL = "sam@gmail.com";
const OUTSIDER_UID = "outsider_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext(verified = true) {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: verified,
  });
}

function employeeContext(uid, email, verified = true) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: verified,
  });
}

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("stores").get());
  await assertFails(db.collection("stores").doc("store_1").get());
  await assertFails(db.collection("employees").get());
  await assertFails(db.collection("time_entries").get());
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const db = adminContext(false).firestore();
  await assertFails(
    db.collection("stores").doc("store_1").set({
      name: "Spoofed Store",
      code: "SP1",
      slotIndex: 0,
      maxEmployees: 10,
      ownerUid: ADMIN_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(db.collection("employees").get());
  await assertFails(db.collection("time_entries").get());
});

test("Admin can create/rename all 3 stores and manage employee records", async () => {
  const db = adminContext().firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    db.collection("stores").doc("store_1").set({
      name: "Downtown Flagship",
      code: "DTN",
      slotIndex: 0,
      maxEmployees: 10,
      ownerUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Rename store_1
  await assertSucceeds(
    db.collection("stores").doc("store_1").update({
      name: "Main Street Hub",
      code: "MSH",
      locationNote: "100 Main St",
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' on employee create
  await assertFails(
    db.collection("employees").doc("emp_bad").set({
      id: "emp_bad",
      storeId: "store_1",
      storeName: "Main Street Hub",
      fullName: "Bad Payload",
      employeeEmail: "bad@gmail.com",
      hourlyRate: 20,
      active: true,
      ownerUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid employee create matching PayrollRepository payload (with BIWEEKLY payFrequency)
  await assertSucceeds(
    db.collection("employees").doc("emp_jordan").set({
      storeId: "store_1",
      storeName: "Main Street Hub",
      fullName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      jobTitle: "Shift Lead",
      hourlyRate: 20.0,
      payFrequency: "BIWEEKLY",
      active: true,
      linkedUid: "",
      ownerUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject invalid payFrequency enum value
  await assertFails(
    db.collection("employees").doc("emp_invalid_freq").set({
      storeId: "store_1",
      storeName: "Main Street Hub",
      fullName: "Invalid Freq",
      employeeEmail: "badfreq@gmail.com",
      hourlyRate: 20.0,
      payFrequency: "MONTHLY",
      active: true,
      ownerUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can toggle payFrequency to WEEKLY
  await assertSucceeds(
    db.collection("employees").doc("emp_jordan").update({
      payFrequency: "WEEKLY",
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(db.collection("stores").get());
  await assertSucceeds(db.collection("employees").get());
});

test("Employee RBAC: can only read own profile, bind linkedUid, and cannot touch stores, rate, or payFrequency", async () => {
  const ts = pastDate(15000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("stores").doc("store_1").set({
      name: "Downtown",
      code: "DTN",
      slotIndex: 0,
      maxEmployees: 10,
      ownerUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("employees").doc("emp_jordan").set({
      storeId: "store_1",
      storeName: "Downtown",
      fullName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      jobTitle: "Associate",
      hourlyRate: 20.0,
      payFrequency: "BIWEEKLY",
      active: true,
      linkedUid: "",
      ownerUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("employees").doc("emp_sam").set({
      storeId: "store_1",
      storeName: "Downtown",
      fullName: "Sam Lee",
      employeeEmail: EMP_B_EMAIL,
      jobTitle: "Cashier",
      hourlyRate: 18.0,
      payFrequency: "WEEKLY",
      active: true,
      linkedUid: "",
      ownerUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const empDb = employeeContext(EMP_A_UID, EMP_A_EMAIL).firestore();

  // Stores are strictly admin-only
  await assertFails(empDb.collection("stores").get());
  await assertFails(empDb.collection("stores").doc("store_1").get());

  // Unfiltered employee list must fail
  await assertFails(empDb.collection("employees").get());

  // Filtered own profile query succeeds
  await assertSucceeds(
    empDb.collection("employees").where("employeeEmail", "==", EMP_A_EMAIL).get()
  );

  // Cannot read another employee
  await assertFails(empDb.collection("employees").doc("emp_sam").get());

  // Cannot raise own hourly rate or alter payFrequency
  await assertFails(
    empDb.collection("employees").doc("emp_jordan").update({
      hourlyRate: 99.0,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    empDb.collection("employees").doc("emp_jordan").update({
      payFrequency: "WEEKLY",
      updatedAt: pastDate(1000),
    })
  );

  // Can bind own linkedUid once on first login
  await assertSucceeds(
    empDb.collection("employees").doc("emp_jordan").update({
      linkedUid: EMP_A_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Outsider cannot read anything
  const outDb = employeeContext(OUTSIDER_UID, "stranger@gmail.com").firestore();
  await assertFails(outDb.collection("employees").doc("emp_jordan").get());
  await assertFails(outDb.collection("employees").get());
});

test("Employee time entries enforce straight-time, 1.5x holiday math, and ownership isolation", async () => {
  const ts = pastDate(20000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("employees").doc("emp_jordan").set({
      storeId: "store_1",
      storeName: "Downtown",
      fullName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      jobTitle: "Associate",
      hourlyRate: 20.0,
      active: true,
      linkedUid: EMP_A_UID,
      ownerUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("time_entries").doc("sam_shift").set({
      storeId: "store_1",
      storeName: "Downtown",
      employeeId: "emp_sam",
      employeeName: "Sam Lee",
      employeeEmail: EMP_B_EMAIL,
      weekStart: "2026-12-28",
      workDate: "2026-12-30",
      regularHours: 8.0,
      holidayHours: 0.0,
      hourlyRate: 18.0,
      regularPay: 144.0,
      holidayPay: 0.0,
      totalPay: 144.0,
      notes: "",
      enteredByUid: EMP_B_UID,
      enteredByRole: "EMPLOYEE",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const empDb = employeeContext(EMP_A_UID, EMP_A_EMAIL).firestore();

  // Valid shift: 6h regular ($120) + 2h holiday @ 1.5x ($60) = $180
  await assertSucceeds(
    empDb.collection("time_entries").doc("jordan_shift_1").set({
      storeId: "store_1",
      storeName: "Downtown",
      employeeId: "emp_jordan",
      employeeName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      weekStart: "2026-12-28",
      workDate: "2026-12-30",
      regularHours: 6.0,
      holidayHours: 2.0,
      hourlyRate: 20.0,
      regularPay: 120.0,
      holidayPay: 60.0,
      totalPay: 180.0,
      notes: "Holiday close",
      enteredByUid: EMP_A_UID,
      enteredByRole: "EMPLOYEE",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Reject tampered hourly rate
  await assertFails(
    empDb.collection("time_entries").doc("jordan_bad_rate").set({
      storeId: "store_1",
      storeName: "Downtown",
      employeeId: "emp_jordan",
      employeeName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      weekStart: "2026-12-28",
      workDate: "2026-12-30",
      regularHours: 4.0,
      holidayHours: 0.0,
      hourlyRate: 50.0,
      regularPay: 200.0,
      holidayPay: 0.0,
      totalPay: 200.0,
      notes: "",
      enteredByUid: EMP_A_UID,
      enteredByRole: "EMPLOYEE",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Reject tampered holiday pay math
  await assertFails(
    empDb.collection("time_entries").doc("jordan_bad_math").set({
      storeId: "store_1",
      storeName: "Downtown",
      employeeId: "emp_jordan",
      employeeName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      weekStart: "2026-12-28",
      workDate: "2026-12-30",
      regularHours: 4.0,
      holidayHours: 2.0,
      hourlyRate: 20.0,
      regularPay: 80.0,
      holidayPay: 999.0,
      totalPay: 1079.0,
      notes: "",
      enteredByUid: EMP_A_UID,
      enteredByRole: "EMPLOYEE",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Reject future timestamp
  await assertFails(
    empDb.collection("time_entries").doc("jordan_future").set({
      storeId: "store_1",
      storeName: "Downtown",
      employeeId: "emp_jordan",
      employeeName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      weekStart: "2026-12-28",
      workDate: "2026-12-30",
      regularHours: 4.0,
      holidayHours: 0.0,
      hourlyRate: 20.0,
      regularPay: 80.0,
      holidayPay: 0.0,
      totalPay: 80.0,
      notes: "",
      enteredByUid: EMP_A_UID,
      enteredByRole: "EMPLOYEE",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject unfiltered list and cross-employee read/delete
  await assertFails(empDb.collection("time_entries").get());
  await assertFails(empDb.collection("time_entries").doc("sam_shift").get());
  await assertFails(empDb.collection("time_entries").doc("sam_shift").delete());

  // Scoped own list succeeds
  await assertSucceeds(
    empDb.collection("time_entries").where("employeeEmail", "==", EMP_A_EMAIL).get()
  );

  // Employee can update their own shift hours & delete it
  await assertSucceeds(
    empDb.collection("time_entries").doc("jordan_shift_1").update({
      regularHours: 5.0,
      holidayHours: 3.0,
      regularPay: 100.0,
      holidayPay: 90.0,
      totalPay: 190.0,
      notes: "Extended holiday shift",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(empDb.collection("time_entries").doc("jordan_shift_1").delete());

  // Valid Off Day entry: 0 hours, $0 pay, isDayOff = true
  await assertSucceeds(
    empDb.collection("time_entries").doc("jordan_off_day").set({
      storeId: "store_1",
      storeName: "Downtown",
      employeeId: "emp_jordan",
      employeeName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      weekStart: "2026-12-25",
      workDate: "2026-12-29",
      regularHours: 0.0,
      holidayHours: 0.0,
      hourlyRate: 20.0,
      regularPay: 0.0,
      holidayPay: 0.0,
      totalPay: 0.0,
      isDayOff: true,
      notes: "Scheduled off day",
      enteredByUid: EMP_A_UID,
      enteredByRole: "EMPLOYEE",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Reject Off Day with non-zero hours
  await assertFails(
    empDb.collection("time_entries").doc("jordan_bad_off_day").set({
      storeId: "store_1",
      storeName: "Downtown",
      employeeId: "emp_jordan",
      employeeName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      weekStart: "2026-12-25",
      workDate: "2026-12-29",
      regularHours: 4.0,
      holidayHours: 0.0,
      hourlyRate: 20.0,
      regularPay: 80.0,
      holidayPay: 0.0,
      totalPay: 80.0,
      isDayOff: true,
      notes: "Should fail",
      enteredByUid: EMP_A_UID,
      enteredByRole: "EMPLOYEE",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Reject worked day (isDayOff = false) with 0 hours
  await assertFails(
    empDb.collection("time_entries").doc("jordan_zero_work").set({
      storeId: "store_1",
      storeName: "Downtown",
      employeeId: "emp_jordan",
      employeeName: "Jordan Patel",
      employeeEmail: EMP_A_EMAIL,
      weekStart: "2026-12-25",
      workDate: "2026-12-29",
      regularHours: 0.0,
      holidayHours: 0.0,
      hourlyRate: 20.0,
      regularPay: 0.0,
      holidayPay: 0.0,
      totalPay: 0.0,
      isDayOff: false,
      notes: "Should fail",
      enteredByUid: EMP_A_UID,
      enteredByRole: "EMPLOYEE",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
});
