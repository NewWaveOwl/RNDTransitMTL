/*
 * Main author(s): Caio (88%)
 * AI-generated: ~55% (source: README ML3 contribution table; ML4B decision log M4B-A3; Jimmy ML4B AI usage summary)
 */

package com.example.rnd_transit_mtl.data.accounts
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.remote.dto.AccountDto
import com.example.rnd_transit_mtl.data.supabase.SupabaseBackend
import com.example.rnd_transit_mtl.model.Accounts.Account
import com.example.rnd_transit_mtl.model.ids.UserId
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpVerifyResult
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class AccountRepository(
    private val authenticatedUserId: UserId,
    private val client: SupabaseClient = SupabaseBackend.client,
    private val onAccountDeleted: () -> Unit = {},
) : IAccountRepository {

    private val mutableAccount = MutableStateFlow<AccountDto?>(null)
    override val loadedAccount: StateFlow<AccountDto?> = mutableAccount.asStateFlow()

    override suspend fun deleteAccount() {
        client.from(TABLE).delete {
            filter {
                eq("user_id", authenticatedUserId.value)
            }
        }
        onAccountDeleted()
    }

    override suspend fun updateAccount(account: AccountDto): Boolean {
        val updated = client.from(TABLE).update(
            {
                set("username", account.username)
                set("preferences", account.preferences)
            },
            {
                select(ACCOUNT_COLUMNS)
                filter {
                    eq("user_id", authenticatedUserId.value)
                }
            }).decodeList<Account>().firstOrNull()?.toDto()

        // Publish the saved row so screens reading loadedAccount (Profile, Settings) see the change.
        if (updated != null) mutableAccount.value = updated
        return updated != null
    }

    override suspend fun getAccount(): AccountDto? {
        return client.from(TABLE)
            .select(ACCOUNT_COLUMNS) {
                filter {
                    eq("user_id", authenticatedUserId.value)
                }
            }
            .decodeSingleOrNull<Account>()
            ?.toDto()
    }

    private companion object {
        const val TABLE = "users"

        // Only the columns Account has: the client rejects unknown keys.
        val ACCOUNT_COLUMNS = Columns.list("user_id", "username", "preferences")
    }

    suspend fun ensureAccount(): Unit {

        client.from(TABLE).upsert(Account(authenticatedUserId, UsernameGenerator.generate())) {
            onConflict = "user_id"
            ignoreDuplicates = true
        }
        if (mutableAccount.value == null) {

            mutableAccount.value = getAccount()

        }

    }

    /** Reloads the profile without replacing session or planner state. */
    suspend fun refreshAccount() {
        if (mutableAccount.value == null) ensureAccount()
        else mutableAccount.value = checkNotNull(getAccount()) { "Account is unavailable." }
    }
}
