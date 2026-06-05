package com.example.parser

import com.example.types.TransactionCategory
import com.example.types.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmartEntryParserTest {

    @Test
    fun testAmountExtractionWithRupeeSymbol() {
        val parsed = SmartEntryParser.parseEntry("Spent ₹150 on petrol")
        assertEquals(150.0, parsed.amount)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(TransactionCategory.TRANSPORT, parsed.category)
    }

    @Test
    fun testAmountExtractionWithRsText() {
        val parsed = SmartEntryParser.parseEntry("Paid rs. 500 for wifi bill")
        assertEquals(500.0, parsed.amount)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(TransactionCategory.UTILITIES, parsed.category)
    }

    @Test
    fun testAmountExtractionWithCommasAndDecimals() {
        val parsed = SmartEntryParser.parseEntry("Got salary of rs 1,250.50 from Google")
        assertEquals(1250.50, parsed.amount)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals(TransactionCategory.SALARY, parsed.category)
        assertEquals("Google", parsed.party)
    }

    @Test
    fun testNoAmountInput() {
        val parsed = SmartEntryParser.parseEntry("Spent some money on dinner with Ramesh")
        assertNull(parsed.amount)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(TransactionCategory.DINING, parsed.category)
        assertEquals("Ramesh", parsed.party)
    }

    @Test
    fun testDefaultTypeIsDebit() {
        val parsed = SmartEntryParser.parseEntry("Chai rs 10")
        assertEquals(10.0, parsed.amount)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(TransactionCategory.DINING, parsed.category)
    }

    @Test
    fun testCreditKeywords() {
        val parsed = SmartEntryParser.parseEntry("Got refund of ₹250 from amazon")
        assertEquals(250.0, parsed.amount)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals(TransactionCategory.SHOPPING, parsed.category)
        assertEquals("amazon", parsed.party)
    }

    @Test
    fun testDiningCategoryChai() {
        val parsed = SmartEntryParser.parseEntry("Spent 40 for chai at cafe with Sameer")
        assertEquals(40.0, parsed.amount)
        assertEquals(TransactionCategory.DINING, parsed.category)
        assertEquals("Sameer", parsed.party)
    }

    @Test
    fun testTransportCategoryOla() {
        val parsed = SmartEntryParser.parseEntry("Paid 350 for ola cab to station")
        assertEquals(350.0, parsed.amount)
        assertEquals(TransactionCategory.TRANSPORT, parsed.category)
    }

    @Test
    fun testShoppingCategoryFlipkart() {
        val parsed = SmartEntryParser.parseEntry("Bought clothes on flipkart for ₹1200")
        assertEquals(1200.0, parsed.amount)
        assertEquals(TransactionCategory.SHOPPING, parsed.category)
    }

    @Test
    fun testHealthCategoryMedicine() {
        val parsed = SmartEntryParser.parseEntry("Spent rs.450 on medicine at Apollo")
        assertEquals(450.0, parsed.amount)
        assertEquals(TransactionCategory.HEALTH, parsed.category)
    }

    @Test
    fun testEntertainmentCategoryNetflix() {
        val parsed = SmartEntryParser.parseEntry("Charged rs 499 for netflix subscription")
        assertEquals(499.0, parsed.amount)
        assertEquals(TransactionCategory.ENTERTAINMENT, parsed.category)
    }

    @Test
    fun testUtilitiesCategoryRecharge() {
        val parsed = SmartEntryParser.parseEntry("Paid 299 for mobile recharge")
        assertEquals(299.0, parsed.amount)
        assertEquals(TransactionCategory.UTILITIES, parsed.category)
    }

    @Test
    fun testTransferCategoryReturned() {
        val parsed = SmartEntryParser.parseEntry("Returned ₹2000 to Suresh")
        assertEquals(2000.0, parsed.amount)
        assertEquals(TransactionType.CREDIT, parsed.type) // returned is credit keyword
        assertEquals(TransactionCategory.TRANSFER, parsed.category)
        assertEquals("Suresh", parsed.party)
    }

    @Test
    fun testStopWordsExtraction() {
        val parsed = SmartEntryParser.parseEntry("Paid ₹150 with a friend")
        assertEquals("friend", parsed.party)
    }

    @Test
    fun testStopWordsExtractionHerMom() {
        val parsed = SmartEntryParser.parseEntry("Received ₹1000 from her mom")
        assertEquals("mom", parsed.party)
    }

    @Test
    fun testConfidenceHigh() {
        val text = "Paid rs.500 for dinner with Sameer"
        val parsed = SmartEntryParser.parseEntry(text)
        val confidence = SmartEntryParser.getParseConfidence(text, parsed)
        assertEquals("high", confidence)
    }

    @Test
    fun testConfidenceMedium() {
        val text = "Some random text with ₹500"
        val parsed = SmartEntryParser.parseEntry(text)
        val confidence = SmartEntryParser.getParseConfidence(text, parsed)
        assertEquals("medium", confidence)
    }

    @Test
    fun testConfidenceLow() {
        val text = "Some random text without numbers"
        val parsed = SmartEntryParser.parseEntry(text)
        val confidence = SmartEntryParser.getParseConfidence(text, parsed)
        assertEquals("low", confidence)
    }
}
