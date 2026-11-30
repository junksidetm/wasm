package com.mrdartsidetm.wasm.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InstagramDao {

    // Account operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: InstagramAccountEntity)

    @Query("SELECT * FROM instagram_account WHERE id = 1 LIMIT 1")
    fun getAccount(): Flow<InstagramAccountEntity?>

    @Query("UPDATE instagram_account SET isDived = :isDived WHERE id = 1")
    suspend fun setDived(isDived: Boolean)

    // Conversation operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversations(conversations: List<InstagramConversationEntity>)

    @Query("SELECT * FROM instagram_conversations ORDER BY lastTimestamp DESC, title ASC")
    fun getAllConversations(): Flow<List<InstagramConversationEntity>>

    @Query("SELECT * FROM instagram_conversations WHERE id = :conversationId LIMIT 1")
    fun getConversation(conversationId: String): Flow<InstagramConversationEntity?>

    @Query("SELECT * FROM instagram_conversations WHERE title LIKE '%' || :query || '%' ORDER BY title ASC")
    fun searchConversations(query: String): Flow<List<InstagramConversationEntity>>

    @Query("UPDATE instagram_conversations SET isArchived = :archived WHERE id = :conversationId")
    suspend fun setConversationArchived(conversationId: String, archived: Boolean)

    @Query("UPDATE instagram_conversations SET isLocked = :locked, isHidden = :hidden WHERE id = :conversationId")
    suspend fun setConversationLockState(conversationId: String, locked: Boolean, hidden: Boolean)

    @Query("UPDATE instagram_conversations SET isLocked = 0, isHidden = 0")
    suspend fun unlockAllConversations()

    @Query("UPDATE instagram_conversations SET avatarPath = :avatarPath WHERE id = :conversationId")
    suspend fun updateConversationAvatar(conversationId: String, avatarPath: String?)

    @Query("DELETE FROM instagram_conversations WHERE id = :conversationId")
    suspend fun deleteConversation(conversationId: String)

    @Query("DELETE FROM instagram_messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)

    @Query("UPDATE instagram_messages SET isOutgoing = (LOWER(sender) = LOWER(:identity)) WHERE conversationId = :conversationId")
    suspend fun updateMessagesOutgoingForIdentity(conversationId: String, identity: String)

    // Message operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<InstagramMessageEntity>)

    @Query("SELECT * FROM instagram_messages WHERE conversationId = :conversationId ORDER BY epochTime ASC, id ASC")
    fun getMessagesForConversation(conversationId: String): Flow<List<InstagramMessageEntity>>

    @Query("SELECT * FROM instagram_messages WHERE conversationId = :conversationId AND (mediaType IS NOT NULL OR mediaPath IS NOT NULL OR mediaPaths IS NOT NULL) ORDER BY epochTime DESC, id DESC")
    fun getMediaMessagesForConversation(conversationId: String): Flow<List<InstagramMessageEntity>>

    @Query("SELECT * FROM instagram_messages WHERE conversationId = :conversationId AND content LIKE '%' || :query || '%' ORDER BY epochTime ASC")
    fun searchMessagesInConversation(conversationId: String, query: String): Flow<List<InstagramMessageEntity>>

    @Query(
        """
        SELECT * FROM instagram_messages
        WHERE content LIKE '%' || :query || '%'
           OR sender LIKE '%' || :query || '%'
           OR timestamp LIKE '%' || :query || '%'
        ORDER BY epochTime DESC, id DESC
        LIMIT 60
        """
    )
    fun searchAllMessages(query: String): Flow<List<InstagramMessageEntity>>

    @Query("SELECT COUNT(*) FROM instagram_messages WHERE conversationId = :conversationId")
    suspend fun getMessageCount(conversationId: String): Int

    // Clean up
    @Query("DELETE FROM instagram_messages")
    suspend fun clearMessages()

    @Query("DELETE FROM instagram_conversations")
    suspend fun clearConversations()

    @Query("DELETE FROM instagram_account")
    suspend fun clearAccount()

    suspend fun clearAll() {
        clearMessages()
        clearConversations()
        clearAccount()
    }
}
