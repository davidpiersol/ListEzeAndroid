package com.listeze.listeze.service

import com.listeze.listeze.domain.GroceryCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleBasedCategorizationServiceTest {
    private val sut = RuleBasedCategorizationService()

    @Test
    fun iceCreamIsFrozenNotDairy() {
        assertEquals(GroceryCategory.Frozen, sut.suggestedCategory("Ice cream"))
        assertEquals(GroceryCategory.Frozen, sut.suggestedCategory("Ben & Jerry's ice cream"))
        assertEquals(GroceryCategory.Frozen, sut.suggestedCategory("gelato"))
    }

    @Test
    fun sourCreamStaysDairy() {
        assertEquals(GroceryCategory.Dairy, sut.suggestedCategory("sour cream"))
        assertEquals(GroceryCategory.Dairy, sut.suggestedCategory("heavy cream"))
    }

    @Test
    fun cherriesAndBerriesAreProduce() {
        assertEquals(GroceryCategory.Produce, sut.suggestedCategory("cherries"))
        assertEquals(GroceryCategory.Produce, sut.suggestedCategory("sweet cherries"))
        assertEquals(GroceryCategory.Produce, sut.suggestedCategory("strawberries"))
    }

    @Test
    fun dairyKeywords() {
        assertEquals(GroceryCategory.Dairy, sut.suggestedCategory("Whole milk"))
        assertEquals(GroceryCategory.Dairy, sut.suggestedCategory("cheddar cheese"))
        assertEquals(GroceryCategory.Dairy, sut.suggestedCategory("Greek yogurt"))
    }

    @Test
    fun produceKeywords() {
        assertEquals(GroceryCategory.Produce, sut.suggestedCategory("Bananas"))
        assertEquals(GroceryCategory.Produce, sut.suggestedCategory("baby spinach"))
    }

    @Test
    fun meatKeywords() {
        assertEquals(GroceryCategory.Meat, sut.suggestedCategory("Chicken breast"))
        assertEquals(GroceryCategory.Meat, sut.suggestedCategory("ground beef"))
    }

    @Test
    fun householdKeywords() {
        assertEquals(GroceryCategory.Household, sut.suggestedCategory("dish soap"))
    }

    @Test
    fun unknownFallsBackToOther() {
        assertEquals(GroceryCategory.Other, sut.suggestedCategory("asdfghjkl"))
    }

    @Test
    fun whitespaceTrimmed() {
        assertEquals(GroceryCategory.Dairy, sut.suggestedCategory("   milk   "))
    }

    @Test
    fun emptyNameIsOther() {
        assertEquals(GroceryCategory.Other, sut.suggestedCategory(""))
    }
}
