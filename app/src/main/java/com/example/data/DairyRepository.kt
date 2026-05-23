package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class DairyRepository(private val dao: DairyDao) {

    // Products
    val allProducts: Flow<List<Product>> = dao.getAllProducts()
    
    suspend fun getProductById(id: Int): Product? = dao.getProductById(id)

    suspend fun saveProduct(product: Product) {
        val existing = dao.getProductById(product.id)
        if (existing != null) {
            if (existing.price != product.price) {
                // Keep trace of price history!
                dao.insertPriceHistory(
                    PriceHistory(
                        productId = product.id,
                        oldPrice = existing.price,
                        newPrice = product.price
                    )
                )
            }
            dao.updateProduct(product)
        } else {
            val newId = dao.insertProduct(product)
            // Initial price history!
            dao.insertPriceHistory(
                PriceHistory(
                    productId = newId.toInt(),
                    oldPrice = 0.0,
                    newPrice = product.price
                )
            )
        }
    }

    suspend fun deleteProduct(product: Product) = dao.deleteProduct(product)

    fun getPriceHistory(productId: Int): Flow<List<PriceHistory>> = dao.getPriceHistory(productId)

    // Customers
    val allCustomers: Flow<List<Customer>> = dao.getAllCustomers()

    suspend fun getCustomerById(id: Int): Customer? = dao.getCustomerById(id)

    suspend fun getCustomerByPhone(phone: String): Customer? = dao.getCustomerByPhone(phone)

    suspend fun registerCustomer(phone: String, fullName: String, password: String = "1234"): Long {
        val existing = dao.getCustomerByPhone(phone)
        return if (existing != null) {
            existing.id.toLong()
        } else {
            dao.insertCustomer(
                Customer(
                    phoneNumber = phone,
                    fullName = fullName,
                    password = password,
                    status = "PENDING",
                    balance = 0.0
                )
            )
        }
    }

    suspend fun updateCustomerStatus(customerId: Int, status: String) {
        val customer = dao.getCustomerById(customerId)
        if (customer != null) {
            dao.updateCustomer(customer.copy(status = status))
        }
    }

    suspend fun adjustCustomerBalance(customerId: Int, adjustment: Double, description: String) {
        val customer = dao.getCustomerById(customerId) ?: return
        val newBalance = customer.balance + adjustment
        dao.updateCustomer(customer.copy(balance = newBalance))
        dao.insertKhataEntry(
            KhataEntry(
                customerId = customerId,
                description = description,
                amount = adjustment,
                balanceAfter = newBalance
            )
        )
    }

    // Addresses
    fun getAddressesForCustomer(customerId: Int): Flow<List<Address>> {
        return dao.getAddressesForCustomer(customerId)
    }

    suspend fun addAddress(address: Address) {
        dao.insertAddress(address)
    }

    suspend fun deleteAddress(id: Int) {
        dao.deleteAddress(id)
    }

    // Orders
    val allOrders: Flow<List<Order>> = dao.getAllOrders()

    fun getOrdersForCustomer(customerId: Int): Flow<List<Order>> {
        return dao.getOrdersForCustomer(customerId)
    }

    suspend fun getOrderWithItems(orderId: Int): Pair<Order?, List<OrderItem>> {
        val order = dao.getOrderById(orderId)
        val items = if (order != null) dao.getOrderItemsForOrder(orderId) else emptyList()
        return Pair(order, items)
    }

    suspend fun createOrder(
        customerId: Int,
        addressId: Int,
        deliveryDate: String,
        deliverySlot: String,
        notes: String,
        items: List<Pair<Product, Int>>
    ): Long {
        var total = 0.0
        val orderIdSeq = dao.insertOrder(
            Order(
                customerId = customerId,
                deliveryDate = deliveryDate,
                deliverySlot = deliverySlot,
                addressId = addressId,
                notes = notes,
                status = "Pending",
                totalAmount = 0.0 // updated below
            )
        )

        for (item in items) {
            val product = item.first
            val qty = item.second
            val priceSnapshot = product.price
            total += priceSnapshot * qty

            dao.insertOrderItem(
                OrderItem(
                    orderId = orderIdSeq.toInt(),
                    productId = product.id,
                    productName = product.name,
                    priceAtOrder = priceSnapshot,
                    quantity = qty
                )
            )
        }

        // Update real order total amount
        val fullOrder = dao.getOrderById(orderIdSeq.toInt())
        if (fullOrder != null) {
            dao.insertOrder(fullOrder.copy(totalAmount = total))
        }

        return orderIdSeq
    }

    suspend fun updateOrderStatus(orderId: Int, status: String) {
        val order = dao.getOrderById(orderId) ?: return
        if (order.status == status) return

        dao.updateOrderStatus(orderId, status)

        // Rule: When order status becomes "Delivered", debit customer ledger (Khata) immediately!
        if (status == "Delivered") {
            val customer = dao.getCustomerById(order.customerId)
            if (customer != null) {
                val newBalance = customer.balance + order.totalAmount
                dao.updateCustomer(customer.copy(balance = newBalance))
                dao.insertKhataEntry(
                    KhataEntry(
                        customerId = order.customerId,
                        description = "Delivered Order #${orderId}",
                        amount = order.totalAmount,
                        balanceAfter = newBalance
                    )
                )
            }
        }
    }

    // Subscriptions
    val allSubscriptions: Flow<List<Subscription>> = dao.getAllSubscriptions()

    fun getSubscriptionsForCustomer(customerId: Int): Flow<List<Subscription>> {
        return dao.getSubscriptionsForCustomer(customerId)
    }

    suspend fun createSubscription(customerId: Int, productId: Int, quantity: Int, frequency: String) {
        dao.insertSubscription(
            Subscription(
                customerId = customerId,
                productId = productId,
                quantity = quantity,
                frequency = frequency
            )
        )
    }

    suspend fun updateSubscription(subscription: Subscription) = dao.updateSubscription(subscription)

    // Khata For Customers
    fun getKhataForCustomer(customerId: Int): Flow<List<KhataEntry>> = dao.getKhataForCustomer(customerId)

    // Payments
    val allPayments: Flow<List<Payment>> = dao.getAllPayments()

    fun getPaymentsForCustomer(customerId: Int): Flow<List<Payment>> = dao.getPaymentsForCustomer(customerId)

    suspend fun recordPayment(customerId: Int, amount: Double, method: String, proofPath: String? = null) {
        dao.insertPayment(
            Payment(
                customerId = customerId,
                amount = amount,
                paymentMethod = method,
                screenshotPath = proofPath,
                isVerified = false
            )
        )
    }

    suspend fun approvePayment(paymentId: Int, customerId: Int, amount: Double) {
        dao.verifyPayment(paymentId, true)
        
        // Post credit update to Customer Khata balance!
        val customer = dao.getCustomerById(customerId)
        if (customer != null) {
            val newBalance = customer.balance - amount
            dao.updateCustomer(customer.copy(balance = newBalance))
            dao.insertKhataEntry(
                KhataEntry(
                    customerId = customerId,
                    description = "Approved UPI Payment",
                    amount = -amount, // Negative for credit
                    balanceAfter = newBalance
                )
            )
        }
    }
    
    suspend fun rejectPayment(paymentId: Int) {
        // Just verify as false or could delete/update
        dao.verifyPayment(paymentId, false)
    }
}
