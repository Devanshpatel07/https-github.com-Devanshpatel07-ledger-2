package com.example.db

import kotlinx.coroutines.flow.Flow

class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val userDao: UserDao,
    private val partyDao: PartyDao
) {

    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactionsFlow()

    suspend fun getTransactionById(id: String): TransactionEntity? {
        return transactionDao.getTransactionById(id)
    }

    suspend fun insert(transaction: TransactionEntity) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun update(transaction: TransactionEntity) {
        transactionDao.updateTransaction(transaction)
    }

    suspend fun delete(transaction: TransactionEntity) {
        transactionDao.deleteTransaction(transaction)
    }

    suspend fun deleteById(id: String) {
        transactionDao.deleteTransactionById(id)
    }

    // --- User profile CRUD ---
    suspend fun getUserByUsername(username: String): UserEntity? {
        return userDao.getUserByUsername(username)
    }

    suspend fun getUserById(id: String): UserEntity? {
        return userDao.getUserById(id)
    }

    suspend fun getAnyUser(): UserEntity? {
        return userDao.getAnyUser()
    }

    suspend fun insertUser(user: UserEntity) {
        userDao.insertUser(user)
    }

    suspend fun updateUser(user: UserEntity) {
        userDao.updateUser(user)
    }

    // --- Parties CRUD ---
    val allParties: Flow<List<PartyEntity>> = partyDao.getAllPartiesFlow()

    suspend fun getPartyById(id: String): PartyEntity? {
        return partyDao.getPartyById(id)
    }

    suspend fun getPartyByName(name: String): PartyEntity? {
        return partyDao.getPartyByName(name)
    }

    suspend fun insertParty(party: PartyEntity) {
        partyDao.insertParty(party)
    }

    suspend fun updateParty(party: PartyEntity) {
        partyDao.updateParty(party)
    }

    suspend fun deleteParty(party: PartyEntity) {
        partyDao.deleteParty(party)
    }
}
