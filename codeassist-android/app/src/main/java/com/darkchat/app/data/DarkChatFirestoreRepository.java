package com.darkchat.app.data;

import androidx.annotation.NonNull;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Java 17 Firestore repository template aligned 1:1 with root /firestore.rules.
 */
public class DarkChatFirestoreRepository {
    private final FirebaseFirestore db;

    public DarkChatFirestoreRepository(@NonNull String databaseId) {
        this.db = FirebaseFirestore.getInstance(databaseId);
    }

    public ListenerRegistration observeConversations(@NonNull String uid,
                                                     @NonNull com.google.firebase.firestore.EventListener<com.google.firebase.firestore.QuerySnapshot> listener) {
        return db.collection("conversations")
                .whereArrayContains("memberUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener(listener);
    }

    public void sendMessage(@NonNull String conversationId,
                            @NonNull String senderUid,
                            @NonNull String senderName,
                            @NonNull List<String> memberUids,
                            @NonNull String body) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("conversationId", conversationId);
        msg.put("senderUid", senderUid);
        msg.put("senderName", senderName);
        msg.put("memberUids", memberUids);
        msg.put("body", body);
        msg.put("kind", "text");
        msg.put("deliveryState", "sent");
        msg.put("editedFlag", false);
        msg.put("deletedForAll", false);
        msg.put("pinnedFlag", false);
        msg.put("createdAt", FieldValue.serverTimestamp());
        msg.put("updatedAt", FieldValue.serverTimestamp());

        db.collection("conversations")
                .document(conversationId)
                .collection("messages")
                .add(msg);
    }
}
