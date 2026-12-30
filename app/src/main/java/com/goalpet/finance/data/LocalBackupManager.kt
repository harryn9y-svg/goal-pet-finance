package com.goalpet.finance.data

import com.goalpet.finance.data.local.BudgetEntity
import com.goalpet.finance.data.local.CategoryEntity
import com.goalpet.finance.data.local.GoalEntity
import com.goalpet.finance.data.local.GoalStatus
import com.goalpet.finance.data.local.PetMilestoneEntity
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.data.local.RecurringTransactionEntity
import com.goalpet.finance.data.local.TransactionEntity
import com.goalpet.finance.data.local.TransactionType
import com.goalpet.finance.data.local.WalletEntity
import com.goalpet.finance.data.local.WalletType
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val wallets: List<WalletEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val milestones: List<PetMilestoneEntity> = emptyList(),
    val recurringTransactions: List<RecurringTransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val schemaVersion: Int = LocalBackupManager.SCHEMA_VERSION,
    val exportedAt: Long = System.currentTimeMillis()
)

object LocalBackupManager {

    const val SCHEMA_VERSION = 2

    fun toJson(
        wallets: List<WalletEntity>,
        goals: List<GoalEntity>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        milestones: List<PetMilestoneEntity>,
        recurringTransactions: List<RecurringTransactionEntity> = emptyList(),
        budgets: List<BudgetEntity> = emptyList(),
        exportedAt: Long = System.currentTimeMillis(),
        prettyIndent: Int = 2
    ): String = toJson(
        payload = BackupPayload(
            wallets = wallets,
            goals = goals,
            transactions = transactions,
            categories = categories,
            milestones = milestones,
            recurringTransactions = recurringTransactions,
            budgets = budgets,
            schemaVersion = SCHEMA_VERSION,
            exportedAt = exportedAt
        ),
        prettyIndent = prettyIndent
    )

    fun toJson(payload: BackupPayload, prettyIndent: Int = 2): String {
        val root = JSONObject().apply {
            put("schemaVersion", payload.schemaVersion)
            put("exportedAt", payload.exportedAt)
            put("wallets", JSONArray().apply {
                payload.wallets.forEach { w ->
                    put(JSONObject().apply {
                        put("id", w.id)
                        put("name", w.name)
                        put("type", w.type.name)
                        put("balance", w.balance)
                        put("icon", w.icon)
                        put("isArchived", w.isArchived)
                        put("createdAt", w.createdAt)
                    })
                }
            })
            put("goals", JSONArray().apply {
                payload.goals.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("description", g.description)
                        put("reason", g.reason)
                        put("icon", g.icon)
                        put("targetAmount", g.targetAmount)
                        put("deadlineEpochDay", g.deadlineEpochDay ?: JSONObject.NULL)
                        put("startEpochDay", g.startEpochDay)
                        put("status", g.status.name)
                        put("walletId", g.walletId)
                        put("petSpecies", g.petSpecies.name)
                        put("petName", g.petName)
                        put("highestStageUnlocked", g.highestStageUnlocked)
                        put("createdAt", g.createdAt)
                        put("completedAt", g.completedAt ?: JSONObject.NULL)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                payload.transactions.forEach { tx ->
                    put(JSONObject().apply {
                        put("id", tx.id)
                        put("type", tx.type.name)
                        put("amount", tx.amount)
                        put("walletId", tx.walletId ?: JSONObject.NULL)
                        put("fromWalletId", tx.fromWalletId ?: JSONObject.NULL)
                        put("toWalletId", tx.toWalletId ?: JSONObject.NULL)
                        put("categoryGroup", tx.categoryGroup)
                        put("categoryDetail", tx.categoryDetail)
                        put("isPlanned", tx.isPlanned)
                        put("note", tx.note)
                        put("timestamp", tx.timestamp)
                    })
                }
            })
            put("categories", JSONArray().apply {
                payload.categories.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("groupName", c.groupName)
                        put("detailName", c.detailName)
                        put("isIncome", c.isIncome)
                        put("isHidden", c.isHidden)
                        put("sortOrder", c.sortOrder)
                    })
                }
            })
            put("milestones", JSONArray().apply {
                payload.milestones.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("goalId", m.goalId)
                        put("code", m.code)
                        put("label", m.label)
                        put("achievedAt", m.achievedAt)
                    })
                }
            })
            put("recurringTransactions", JSONArray().apply {
                payload.recurringTransactions.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("type", r.type.name)
                        put("amount", r.amount)
                        put("walletId", r.walletId ?: JSONObject.NULL)
                        put("fromWalletId", r.fromWalletId ?: JSONObject.NULL)
                        put("toWalletId", r.toWalletId ?: JSONObject.NULL)
                        put("categoryGroup", r.categoryGroup)
                        put("categoryDetail", r.categoryDetail)
                        put("note", r.note)
                        put("dayOfMonth", r.dayOfMonth)
                        put("isActive", r.isActive)
                        put("lastExecutedEpochDay", r.lastExecutedEpochDay ?: JSONObject.NULL)
                        put("createdAt", r.createdAt)
                    })
                }
            })
            put("budgets", JSONArray().apply {
                payload.budgets.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("categoryGroup", b.categoryGroup)
                        put("monthlyLimit", b.monthlyLimit)
                        put("isActive", b.isActive)
                        put("createdAt", b.createdAt)
                    })
                }
            })
        }
        return if (prettyIndent > 0) root.toString(prettyIndent) else root.toString()
    }

    fun fromJson(jsonString: String): BackupPayload {
        val root = JSONObject(jsonString)
        val schemaVersion = root.optInt("schemaVersion", SCHEMA_VERSION)
        val exportedAt = root.optLong("exportedAt", 0L)

        val wallets = root.optJSONArray("wallets").toList { obj ->
            WalletEntity(
                id = obj.getString("id"),
                name = obj.optString("name", ""),
                type = parseEnum(obj.optString("type", ""), WalletType.CUSTOM),
                balance = obj.optLong("balance", 0L),
                icon = obj.optString("icon", "👛"),
                isArchived = obj.optBoolean("isArchived", false),
                createdAt = obj.optLong("createdAt", 0L)
            )
        }

        val goals = root.optJSONArray("goals").toList { obj ->
            GoalEntity(
                id = obj.getString("id"),
                name = obj.optString("name", ""),
                description = obj.optString("description", ""),
                reason = obj.optString("reason", ""),
                icon = obj.optString("icon", "🎯"),
                targetAmount = obj.optLong("targetAmount", 0L),
                deadlineEpochDay = obj.optNullableLong("deadlineEpochDay"),
                startEpochDay = obj.optLong("startEpochDay", 0L),
                status = parseEnum(obj.optString("status", ""), GoalStatus.ACTIVE),
                walletId = obj.getString("walletId"),
                petSpecies = parseEnum(obj.optString("petSpecies", ""), PetSpecies.MOCHI),
                petName = obj.optString("petName", "Mochi"),
                highestStageUnlocked = obj.optInt("highestStageUnlocked", 0),
                createdAt = obj.optLong("createdAt", 0L),
                completedAt = obj.optNullableLong("completedAt")
            )
        }

        val transactions = root.optJSONArray("transactions").toList { obj ->
            TransactionEntity(
                id = obj.getString("id"),
                type = parseEnum(obj.optString("type", ""), TransactionType.EXPENSE),
                amount = obj.optLong("amount", 0L),
                walletId = obj.optNullableString("walletId"),
                fromWalletId = obj.optNullableString("fromWalletId"),
                toWalletId = obj.optNullableString("toWalletId"),
                categoryGroup = obj.optString("categoryGroup", ""),
                categoryDetail = obj.optString("categoryDetail", ""),
                isPlanned = obj.optBoolean("isPlanned", true),
                note = obj.optString("note", ""),
                timestamp = obj.optLong("timestamp", 0L)
            )
        }

        val categories = root.optJSONArray("categories").toList { obj ->
            CategoryEntity(
                id = obj.getString("id"),
                groupName = obj.optString("groupName", ""),
                detailName = obj.optString("detailName", ""),
                isIncome = obj.optBoolean("isIncome", false),
                isHidden = obj.optBoolean("isHidden", false),
                sortOrder = obj.optInt("sortOrder", 0)
            )
        }

        val milestones = root.optJSONArray("milestones").toList { obj ->
            PetMilestoneEntity(
                id = obj.getString("id"),
                goalId = obj.getString("goalId"),
                code = obj.optString("code", ""),
                label = obj.optString("label", ""),
                achievedAt = obj.optLong("achievedAt", 0L)
            )
        }

        val recurringTransactions = root.optJSONArray("recurringTransactions").toList { obj ->
            RecurringTransactionEntity(
                id = obj.getString("id"),
                type = parseEnum(obj.optString("type", ""), TransactionType.EXPENSE),
                amount = obj.optLong("amount", 0L),
                walletId = obj.optNullableString("walletId"),
                fromWalletId = obj.optNullableString("fromWalletId"),
                toWalletId = obj.optNullableString("toWalletId"),
                categoryGroup = obj.optString("categoryGroup", ""),
                categoryDetail = obj.optString("categoryDetail", ""),
                note = obj.optString("note", ""),
                dayOfMonth = obj.optInt("dayOfMonth", 1),
                isActive = obj.optBoolean("isActive", true),
                lastExecutedEpochDay = obj.optNullableLong("lastExecutedEpochDay"),
                createdAt = obj.optLong("createdAt", 0L)
            )
        }

        val budgets = root.optJSONArray("budgets").toList { obj ->
            BudgetEntity(
                id = obj.getString("id"),
                categoryGroup = obj.optString("categoryGroup", ""),
                monthlyLimit = obj.optLong("monthlyLimit", 0L),
                isActive = obj.optBoolean("isActive", true),
                createdAt = obj.optLong("createdAt", 0L)
            )
        }

        return BackupPayload(
            wallets = wallets,
            goals = goals,
            transactions = transactions,
            categories = categories,
            milestones = milestones,
            recurringTransactions = recurringTransactions,
            budgets = budgets,
            schemaVersion = schemaVersion,
            exportedAt = exportedAt
        )
    }

    private inline fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val result = ArrayList<T>(length())
        for (i in 0 until length()) {
            val item = optJSONObject(i) ?: continue
            result.add(mapper(item))
        }
        return result
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key)

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private inline fun <reified E : Enum<E>> parseEnum(raw: String, fallback: E): E =
        runCatching { enumValueOf<E>(raw) }.getOrDefault(fallback)
}
