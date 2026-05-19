const { setGlobalOptions } = require("firebase-functions");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");

admin.initializeApp();

setGlobalOptions({ maxInstances: 10 });

exports.sendMessageNotification = onDocumentCreated(
  "chats/{chatId}/messages/{messageId}",
  async (event) => {
    const messageData = event.data.data();

    if (!messageData) {
      return;
    }

    const chatId = event.params.chatId;

    const text = messageData.text || "";
    const senderUid = messageData.senderUid || "";
    const receiverUid = messageData.receiverUid || "";

    if (!text || !senderUid || !receiverUid) {
      return;
    }

    const db = admin.firestore();

    const receiverDoc = await db.collection("users").doc(receiverUid).get();

    if (!receiverDoc.exists) {
      return;
    }

    const receiverData = receiverDoc.data();
    const fcmToken = receiverData.fcmToken;

    if (!fcmToken) {
      return;
    }

    const senderDoc = await db.collection("users").doc(senderUid).get();

    let senderName = "Жаңа хабарлама";

    if (senderDoc.exists) {
      const senderData = senderDoc.data();
      senderName = senderData.fullName || senderData.email || "Жаңа хабарлама";
    }

    const payload = {
      token: fcmToken,
      notification: {
        title: senderName,
        body: text,
      },
      data: {
        type: "chat_message",
        chatId: chatId,
        senderUid: senderUid,
        senderName: senderName,
        senderEmail: senderDoc.exists ? (senderDoc.data().email || "") : "",
      },
      android: {
        priority: "high",
        notification: {
          channelId: "chat_messages",
          clickAction: "OPEN_CHAT",
        },
      },
    };

    await admin.messaging().send(payload);
  }
);