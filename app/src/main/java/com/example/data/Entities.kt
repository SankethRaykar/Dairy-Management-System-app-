package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val category: String, // "Milk", "Ghee", "Paneer", "Curd", "Butter", "Cheese", "Ice Cream"
    val unitType: String, // "Packet", "Piece", "Kg", "Gram", "Litre", "ml", "Box", "Tray"
    val price: Double,
    val stock: Int,
    val isActive: Boolean = true,
    val imageUrl: String = "" // For display purposes
)

@Entity(tableName = "product_price_history")
data class PriceHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val oldPrice: Double,
    val newPrice: Double,
    val changedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val phoneNumber: String,
    val fullName: String,
    val password: String = "1234",
    val status: String = "PENDING", // "PENDING", "APPROVED", "REJECTED"
    val balance: Double = 0.0, // Ledger balance (debit positive, credit negative)
    val registeredAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "addresses")
data class Address(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int,
    val name: String, // "Home", "Office", "Farm"
    val addressLine: String,
    val landmark: String,
    val area: String,
    val city: String,
    val pincode: String
)

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int,
    val deliveryDate: String, // "YYYY-MM-DD"
    val deliverySlot: String, // "5 AM – 7 AM", "7 AM – 9 AM", "5 PM – 7 PM"
    val addressId: Int,
    val notes: String = "",
    val status: String = "Pending", // "Pending", "Confirmed", "Preparing", "Out For Delivery", "Delivered", "Cancelled"
    val totalAmount: Double,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "order_items")
data class OrderItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int,
    val productId: Int,
    val productName: String,
    val priceAtOrder: Double, // Price snapshotted at time of order creation
    val quantity: Int
)

@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int,
    val productId: Int,
    val quantity: Int,
    val frequency: String, // "Daily", "Alternate Day", "Weekly", "Custom"
    val pausedFrom: String? = null, // "YYYY-MM-DD" or null
    val pausedTo: String? = null, // "YYYY-MM-DD" or null
    val isActive: Boolean = true
)

@Entity(tableName = "khata_entries")
data class KhataEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val description: String, // e.g. "Order #12 Delivery", "UPI Payment Pending Verification", "UPI Payment Approved"
    val amount: Double, // positive = debit, negative = credit
    val balanceAfter: Double
)

@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int,
    val amount: Double,
    val paymentDate: Long = System.currentTimeMillis(),
    val paymentMethod: String, // "UPI", "Cash"
    val screenshotPath: String? = null, // simulates a local image path or indicator
    val isVerified: Boolean = false // Admin verifies screenshots to update balance
)
