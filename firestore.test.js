const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEAM_ID = "ikarus_main";
const MUHAMMED_UID = "uid_muhammed_admin";
const MEMBER_UID = "uid_team_member";
const OUTSIDER_UID = "uid_outsider";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated access to team workspace and subcollections is denied", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("teams").doc(TEAM_ID).get());
  await assertFails(unauth.collection("teams").doc(TEAM_ID).collection("messages").get());
  await assertFails(unauth.collection("teams").doc(TEAM_ID).collection("notifications").get());
  await assertFails(
    unauth.collection("teams").doc(TEAM_ID).set({
      ownerUid: MUHAMMED_UID,
      teamName: "İkarus",
      memberUids: [MUHAMMED_UID],
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Team workspace create, member join, per-member tasks, notifications, and messages succeed", async () => {
  const muhammedDb = testEnv.authenticatedContext(MUHAMMED_UID, {
    email: "ikarusokulhesabi@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).set({
      ownerUid: MUHAMMED_UID,
      teamName: "İkarus Ekip Paneli",
      memberUids: [MUHAMMED_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const fakeHash = "a".repeat(64);
  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("members").doc("member_muhammed").set({
      teamId: TEAM_ID,
      createdByUid: MUHAMMED_UID,
      memberUids: [MUHAMMED_UID],
      fullName: "Muhammed",
      roleTitle: "Yönetici",
      username: "muhammed",
      passwordHash: fakeHash,
      adminFlag: true,
      canPostAnnouncement: true,
      canEditSchedule: true,
      canSendNotification: true,
      canDisableReminders: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("members").doc("member_demir").set({
      teamId: TEAM_ID,
      createdByUid: MUHAMMED_UID,
      memberUids: [MUHAMMED_UID],
      fullName: "Demir Kutay Savaşal",
      roleTitle: "Takım Kaptanı",
      username: "demir",
      passwordHash: fakeHash,
      adminFlag: false,
      canPostAnnouncement: true,
      canEditSchedule: true,
      canSendNotification: true,
      canDisableReminders: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject extra `id` field or ghost field
  await assertFails(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("members").doc("member_bad").set({
      id: "member_bad",
      teamId: TEAM_ID,
      createdByUid: MUHAMMED_UID,
      memberUids: [MUHAMMED_UID],
      fullName: "Bad",
      roleTitle: "Member",
      username: "baduser",
      passwordHash: fakeHash,
      adminFlag: false,
      canPostAnnouncement: false,
      canEditSchedule: false,
      canSendNotification: false,
      canDisableReminders: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create per-member task & partial toggle update
  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("tasks").doc("task_1").set({
      teamId: TEAM_ID,
      createdByUid: MUHAMMED_UID,
      memberUids: [MUHAMMED_UID],
      targetMemberId: "member_demir",
      title: "Gövde montajı",
      description: "",
      weekNumber: 13,
      weekRangeLabel: "30 Kas - 6 Ara",
      dueDateLabel: "Cuma",
      reminderTimeLabel: "15:30",
      assigneeName: "Demir Kutay Savaşal",
      category: "Kişisel",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("tasks").doc("task_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Create direct notification & query with memberUids filter
  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("notifications").doc("notif_1").set({
      teamId: TEAM_ID,
      createdByUid: MUHAMMED_UID,
      memberUids: [MUHAMMED_UID],
      targetMemberId: "member_demir",
      targetMemberName: "Demir Kutay Savaşal",
      title: "İkarus Bildirim",
      message: "Toplantı 16:00'da başlıyor",
      category: "DIRECT",
      senderMemberId: "member_muhammed",
      senderName: "Muhammed",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("notifications")
      .where("memberUids", "array-contains", MUHAMMED_UID)
      .get()
  );

  // Update member username & canDisableReminders permission
  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("members").doc("member_demir").update({
      username: "demir_kaptan",
      canDisableReminders: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create chat message with attachment fields & pin toggle
  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("messages").doc("msg_1").set({
      teamId: TEAM_ID,
      createdByUid: MUHAMMED_UID,
      memberUids: [MUHAMMED_UID],
      channel: "Uçuş Dinamiği",
      senderMemberId: "member_muhammed",
      senderName: "Muhammed",
      senderRole: "Mekanik Sorumlusu",
      senderAdmin: true,
      content: "Selam ekip!",
      timeLabel: "10:00",
      pinned: false,
      attachmentType: "",
      attachmentName: "",
      attachmentMimeType: "",
      attachmentDataBase64: "",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("messages").doc("msg_1").update({
      pinned: true,
    })
  );

  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("messages")
      .where("memberUids", "array-contains", MUHAMMED_UID)
      .get()
  );

  // Unfiltered list query without memberUids must fail
  await assertFails(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("messages").get()
  );

  // Team member / Muhammed can delete chat messages
  await assertSucceeds(
    muhammedDb.collection("teams").doc(TEAM_ID).collection("messages").doc("msg_1").delete()
  );
});

test("Outsider cannot read, modify, or delete team documents", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = new Date(Date.now() - 5000);
    await db.collection("teams").doc(TEAM_ID).set({
      ownerUid: MUHAMMED_UID,
      teamName: "İkarus Ekip Paneli",
      memberUids: [MUHAMMED_UID, MEMBER_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("teams").doc(TEAM_ID).collection("announcements").doc("ann_1").set({
      teamId: TEAM_ID,
      createdByUid: MUHAMMED_UID,
      memberUids: [MUHAMMED_UID, MEMBER_UID],
      title: "Önemli",
      content: "Toplantı var",
      authorName: "Muhammed",
      authorRole: "Yönetici",
      dateLabel: "01.12.2026",
      pinned: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("teams").doc(TEAM_ID).collection("messages").doc("msg_protected").set({
      teamId: TEAM_ID,
      createdByUid: MEMBER_UID,
      memberUids: [MUHAMMED_UID, MEMBER_UID],
      channel: "Genel",
      senderMemberId: "member_demir",
      senderName: "Demir Kutay Savaşal",
      senderRole: "Takım Kaptanı",
      senderAdmin: false,
      content: "Korunan mesaj",
      timeLabel: "11:00",
      pinned: false,
      attachmentType: "",
      attachmentName: "",
      attachmentMimeType: "",
      attachmentDataBase64: "",
      createdAt: ts,
    });
  });

  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  await assertFails(
    outsiderDb.collection("teams").doc(TEAM_ID).collection("announcements").doc("ann_1").get()
  );
  await assertFails(
    outsiderDb.collection("teams").doc(TEAM_ID).collection("announcements").get()
  );
  await assertFails(
    outsiderDb.collection("teams").doc(TEAM_ID).collection("announcements")
      .where("memberUids", "array-contains", MUHAMMED_UID)
      .get()
  );
  await assertFails(
    outsiderDb.collection("teams").doc(TEAM_ID).collection("announcements").doc("ann_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    outsiderDb.collection("teams").doc(TEAM_ID).collection("messages").doc("msg_protected").delete()
  );
});
