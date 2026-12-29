package com.goalpet.finance.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter fun fromWalletType(v: WalletType): String = v.name
    @TypeConverter fun toWalletType(v: String): WalletType = WalletType.valueOf(v)

    @TypeConverter fun fromGoalStatus(v: GoalStatus): String = v.name
    @TypeConverter fun toGoalStatus(v: String): GoalStatus = GoalStatus.valueOf(v)

    @TypeConverter fun fromTxType(v: TransactionType): String = v.name
    @TypeConverter fun toTxType(v: String): TransactionType = TransactionType.valueOf(v)

    @TypeConverter fun fromPetSpecies(v: PetSpecies): String = v.name
    @TypeConverter fun toPetSpecies(v: String): PetSpecies = PetSpecies.valueOf(v)
}

@Database(
    entities = [
        WalletEntity::class,
        GoalEntity::class,
        TransactionEntity::class,
        CategoryEntity::class,
        PetMilestoneEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun goalDao(): GoalDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun petMilestoneDao(): PetMilestoneDao

    companion object {
        const val MAIN_WALLET_ID = "wallet_main"
        const val SPENDING_WALLET_ID = "wallet_spending"
        const val SAVINGS_WALLET_ID = "wallet_savings"
        const val INVESTMENT_WALLET_ID = "wallet_investment"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "goalpet_finance.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
