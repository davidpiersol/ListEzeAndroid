package com.listeze.listeze.domain

data class SeedStoreDefinition(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Double
)

object StoreSeedCatalog {
    val albuquerqueMVP: List<SeedStoreDefinition> = listOf(
        SeedStoreDefinition("Walmart Supercenter", 35.1314, -106.5311, 175.0),
        SeedStoreDefinition("Target", 35.1765, -106.5578, 150.0),
        SeedStoreDefinition("Smith's", 35.1173, -106.6054, 140.0),
        SeedStoreDefinition("Costco Wholesale", 35.1450, -106.5760, 180.0),
        SeedStoreDefinition("Albertsons", 35.1533, -106.5925, 140.0),
        SeedStoreDefinition("Sam's Club", 35.1722, -106.5853, 175.0),
        SeedStoreDefinition("Whole Foods Market", 35.1041, -106.5808, 130.0),
        SeedStoreDefinition("Trader Joe's", 35.1319, -106.5303, 120.0),
        SeedStoreDefinition("Sprouts Farmers Market", 35.1084, -106.5723, 130.0),
        SeedStoreDefinition("The Home Depot", 35.1742, -106.6148, 170.0),
        SeedStoreDefinition("Lowe's Home Improvement", 35.1298, -106.6038, 170.0),
        SeedStoreDefinition("Walgreens", 35.0884, -106.6508, 120.0),
        SeedStoreDefinition("CVS Pharmacy", 35.1326, -106.5319, 120.0),
        SeedStoreDefinition("Best Buy", 35.1485, -106.5868, 130.0)
    )
}
