package com.darkchat.app.data;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure Java 17 Firebase Firestore repository blueprint for CodeAssist builds.
 * Copy app/google-services.json into codeassist-android/app/ before building.
 */
public class DarkChatFirestoreRepository {
    private final FirebaseFirestore db;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    public DarkChatFirestoreRepository(String databaseId) {
        this.db = FirebaseFirestore.getInstance(databaseId);
    }

    public ListenerRegistration observeConversations(
        String uid,
        com.google.firebase.firestore.EventListener<com.google.firebase.firestore.QuerySnapshot> listener
    ) {
        return db.collection("conversations")
            .whereArrayContains("memberUids", uid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener(listener);
    }

    public void sendMessage(
        String conversationId,
        String senderName,
        List<String> memberUids,
        String bodyText
    ) {
        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();
        Map<String, Object> msg = new HashMap<>();
        msg.put("conversationId", conversationId);
        msg.put("senderUid", uid);
        msg.put("senderName", senderName);
        msg.put("memberUids", memberUids);
        msg.put("body", bodyText.trim());
        msg.put("kind", "text");
        msg.put("createdAt", FieldValue.serverTimestamp());
        msg.put("updatedAt", FieldValue.serverTimestamp());
        db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .add(msg);
    }
}
