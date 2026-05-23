package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class Role { CUSTOMER, ADMIN }
enum class LoginStep { PHONE, NAME, OTP, APPROVED_WAIT, LOGGED_IN }

class DairyViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val dao = db.dao()
    val repository = DairyRepository(dao)

    // Language state: "en" or "kn"
    val language = MutableStateFlow("en")

    // Active workspace mode: CUSTOMER or ADMIN
    val currentRole = MutableStateFlow(Role.CUSTOMER)

    // --- Authentication States ---
    val loginStep = MutableStateFlow(LoginStep.PHONE)
    val phoneInput = MutableStateFlow("")
    val nameInput = MutableStateFlow("")
    val passwordInput = MutableStateFlow("")
    val pinError = MutableStateFlow<String?>(null)
    
    // Logged in customer holder
    val currentUser = MutableStateFlow<Customer?>(null)

    // --- Data Streams mapped to Flows ---
    val products = repository.allProducts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allCustomers = repository.allCustomers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allOrders = repository.allOrders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allPayments = repository.allPayments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allSubscriptions = repository.allSubscriptions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Customer Specific Flows ---
    private val _currentAddresses = MutableStateFlow<List<Address>>(emptyList())
    val currentAddresses: StateFlow<List<Address>> = _currentAddresses.asStateFlow()

    private val _currentOrders = MutableStateFlow<List<Order>>(emptyList())
    val currentOrders: StateFlow<List<Order>> = _currentOrders.asStateFlow()

    private val _currentKhata = MutableStateFlow<List<KhataEntry>>(emptyList())
    val currentKhata: StateFlow<List<KhataEntry>> = _currentKhata.asStateFlow()

    private val _currentSubs = MutableStateFlow<List<Subscription>>(emptyList())
    val currentSubs: StateFlow<List<Subscription>> = _currentSubs.asStateFlow()

    // --- Cart System ---
    private val _cart = MutableStateFlow<Map<Product, Int>>(emptyMap())
    val cart: StateFlow<Map<Product, Int>> = _cart.asStateFlow()

    // --- App Notification/Toast State ---
    val feedbackMessage = MutableStateFlow<String?>(null)

    init {
        // Automatically pre-populate default dairy database if empty!
        prepopulateDatabase()
        
        // Reactively reload structures when Logged-in Customer changes
        viewModelScope.launch {
            currentUser.collect { cust ->
                if (cust != null) {
                    loadCustomerData(cust.id)
                } else {
                    _currentAddresses.value = emptyList()
                    _currentOrders.value = emptyList()
                    _currentKhata.value = emptyList()
                    _currentSubs.value = emptyList()
                }
            }
        }

        // Reactively monitor customer information (like status approval and balance updates) in the database
        viewModelScope.launch {
            allCustomers.collect { customers ->
                val current = currentUser.value
                if (current != null) {
                    val updated = customers.find { it.id == current.id }
                    if (updated != null) {
                        if (updated.status != current.status || updated.balance != current.balance) {
                            currentUser.value = updated
                            if (updated.status == "APPROVED" && loginStep.value == LoginStep.APPROVED_WAIT) {
                                loginStep.value = LoginStep.LOGGED_IN
                                feedbackMessage.value = "Your profile has been approved by admin!"
                            }
                        }
                    }
                }
            }
        }
    }

    private fun prepopulateDatabase() {
        viewModelScope.launch {
            val existingProducts = dao.getAllProducts().firstOrNull() ?: emptyList()
            if (existingProducts.isEmpty()) {
                val defaults = listOf(
                    Product(
                        name = "Nandini Blue Milk (Pasteurized)",
                        description = "Nandini Fresh Toned Milk, ideal for tea, coffee, and daily drinking.",
                        category = "Milk",
                        unitType = "Litre",
                        price = 44.0,
                        stock = 150,
                        imageUrl = "https://images.unsplash.com/photo-1550583724-b2692b85b150?w=500&q=80"
                    ),
                    Product(
                        name = "Nandini GoodLife Special Tetrapack",
                        description = "UHT processed long life milk, no refrigeration required until opened.",
                        category = "Milk",
                        unitType = "Litre",
                        price = 56.0,
                        stock = 100,
                        imageUrl = "https://images.unsplash.com/photo-1563636619-e9143da7973b?w=500&q=80"
                    ),
                    Product(
                        name = "Nandini Fresh Curd Packet",
                        description = "Thick, creamy, and healthy set curd prepared under hygienic conditions.",
                        category = "Curd",
                        unitType = "Gram",
                        price = 28.0,
                        stock = 90,
                        imageUrl = "https://images.unsplash.com/photo-1488477181946-6428a0291777?w=500&q=80"
                    ),
                    Product(
                        name = "Manoj Special Paneer Block",
                        description = "Soft, fresh, premium dairy paneer crafted daily. High protein content.",
                        category = "Paneer",
                        unitType = "Kg",
                        price = 320.0,
                        stock = 45,
                        imageUrl = "https://images.unsplash.com/photo-1589135306090-e5552a1e6a04?w=500&q=80"
                    ),
                    Product(
                        name = "Nandini Cow Ghee Jar",
                        description = "Pure granular aromatic cow ghee made from butter. Adds royal flavor to meals.",
                        category = "Ghee",
                        unitType = "Litre",
                        price = 680.0,
                        stock = 30,
                        imageUrl = "https://images.unsplash.com/photo-1549421263-5494de28a6f3?w=500&q=80"
                    ),
                    Product(
                        name = "Salted Dairy Butter Block",
                        description = "Premium table butter, yellow, rich, and perfect for spreading.",
                        category = "Butter",
                        unitType = "Gram",
                        price = 110.0,
                        stock = 60,
                        imageUrl = "https://images.unsplash.com/photo-1589985270826-4b7bb135bc9d?w=500&q=80"
                    )
                )
                for (item in defaults) {
                    repository.saveProduct(item)
                }

                // Add a sample test approved account
                val testCustId = repository.registerCustomer("9876543210", "Sanketh Kumar")
                repository.updateCustomerStatus(testCustId.toInt(), "APPROVED")
                
                // Add default address
                repository.addAddress(
                    Address(
                        customerId = testCustId.toInt(),
                        name = "Home Address",
                        addressLine = "#12, 4th Cross, Gokula Extension",
                        landmark = "Behind Nandini Milk Booth",
                        area = "Mathikere",
                        city = "Bengaluru",
                        pincode = "560054"
                    )
                )

                // Populate an initial payment scenario
                val samplePayId = dao.insertPayment(
                    Payment(
                        customerId = testCustId.toInt(),
                        amount = 500.0,
                        paymentMethod = "UPI",
                        screenshotPath = "sample_screenshot.png",
                        isVerified = false
                    )
                )
            }
        }
    }

    private fun loadCustomerData(customerId: Int) {
        viewModelScope.launch {
            // Hot flow observations
            repository.getAddressesForCustomer(customerId).collect { _currentAddresses.value = it }
        }
        viewModelScope.launch {
            repository.getOrdersForCustomer(customerId).collect { _currentOrders.value = it }
        }
        viewModelScope.launch {
            repository.getKhataForCustomer(customerId).collect { _currentKhata.value = it }
        }
        viewModelScope.launch {
            repository.getSubscriptionsForCustomer(customerId).collect { _currentSubs.value = it }
        }
    }

    // Refresh user model from database (to fetch latest outstanding balance)
    fun reloadCurrentUser() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val fresh = repository.getCustomerById(user.id)
            if (fresh != null) {
                currentUser.value = fresh
            }
        }
    }

    // --- LANGUAGE TOGGLES ---
    fun toggleLanguage() {
        language.value = if (language.value == "en") "kn" else "en"
    }

    // --- AUTH ACTIONS ---
    fun submitPhoneNumber() {
        if (phoneInput.value.length < 10) {
            feedbackMessage.value = "Enter a valid 10-digit number"
            return
        }
        viewModelScope.launch {
            val cust = repository.getCustomerByPhone(phoneInput.value)
            if (cust == null) {
                // Not registered yet, prompt for name and password
                loginStep.value = LoginStep.NAME
            } else {
                // Wait for Password verification page
                loginStep.value = LoginStep.OTP
            }
        }
    }

    fun submitNameAndRegister() {
        if (nameInput.value.trim().isEmpty()) {
            feedbackMessage.value = "Name cannot be empty"
            return
        }
        if (passwordInput.value.trim().length < 4) {
            feedbackMessage.value = "Password must be at least 4 characters"
            return
        }
        viewModelScope.launch {
            val newId = repository.registerCustomer(
                phone = phoneInput.value,
                fullName = nameInput.value,
                password = passwordInput.value
            )
            val cust = repository.getCustomerById(newId.toInt())
            if (cust != null) {
                currentUser.value = cust
                loginStep.value = LoginStep.APPROVED_WAIT
                feedbackMessage.value = "Successfully registered! Awaiting admin approval."
            }
        }
    }

    fun submitPasswordAndVerify() {
        if (passwordInput.value.isEmpty()) {
            pinError.value = "Password cannot be empty"
            return
        }
        pinError.value = null
        viewModelScope.launch {
            val cust = repository.getCustomerByPhone(phoneInput.value)
            if (cust != null) {
                if (cust.password == passwordInput.value) {
                    if (cust.status == "APPROVED") {
                        currentUser.value = cust
                        loginStep.value = LoginStep.LOGGED_IN
                        feedbackMessage.value = "Welcome back, ${cust.fullName}!"
                    } else {
                        currentUser.value = cust
                        loginStep.value = LoginStep.APPROVED_WAIT
                        feedbackMessage.value = "Awaiting admin approval"
                    }
                } else {
                    pinError.value = "Incorrect password! Please try again."
                }
            } else {
                pinError.value = "User profile not found."
            }
        }
    }

    fun logout() {
        currentUser.value = null
        phoneInput.value = ""
        nameInput.value = ""
        passwordInput.value = ""
        loginStep.value = LoginStep.PHONE
    }

    // --- CART ACTIONS ---
    fun addToCart(product: Product) {
        val currentQty = _cart.value[product] ?: 0
        val updated = _cart.value.toMutableMap()
        updated[product] = currentQty + 1
        _cart.value = updated
        feedbackMessage.value = "${product.name} added to cart!"
    }

    fun updateCartQty(product: Product, newQty: Int) {
        val updated = _cart.value.toMutableMap()
        if (newQty <= 0) {
            updated.remove(product)
        } else {
            updated[product] = newQty
        }
        _cart.value = updated
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    // --- ORDER & SCHEDULING ACTIONS ---
    fun checkoutAndPlaceOrder(
        addressId: Int,
        deliveryDate: String,
        deliverySlot: String,
        notes: String
    ) {
        val cust = currentUser.value ?: return
        val currentCart = _cart.value
        if (currentCart.isEmpty()) return

        viewModelScope.launch {
            val list = currentCart.map { Pair(it.key, it.value) }
            repository.createOrder(
                customerId = cust.id,
                addressId = addressId,
                deliveryDate = deliveryDate,
                deliverySlot = deliverySlot,
                notes = notes,
                items = list
            )
            clearCart()
            reloadCurrentUser()
            feedbackMessage.value = "Order placed successfully!"
        }
    }

    // --- SUBSCRIPTION ACTIONS ---
    fun addSubscription(product: Product, quantity: Int, frequency: String) {
        val cust = currentUser.value ?: return
        viewModelScope.launch {
            repository.createSubscription(
                customerId = cust.id,
                productId = product.id,
                quantity = quantity,
                frequency = frequency
            )
            feedbackMessage.value = "New recurring subscription established!"
        }
    }

    fun toggleSubscriptionPause(subscription: Subscription, pauseStart: String?, pauseEnd: String?) {
        viewModelScope.launch {
            repository.updateSubscription(
                subscription.copy(
                    pausedFrom = pauseStart,
                    pausedTo = pauseEnd,
                    isActive = pauseStart == null // paused if date is set
                )
            )
            feedbackMessage.value = if (pauseStart == null) "Subscription resumed!" else "Subscription paused from $pauseStart to $pauseEnd"
        }
    }

    // --- ADDRESS ACTIONS ---
    fun addAddress(name: String, addressLine: String, landmark: String, area: String, city: String, pincode: String) {
        val cust = currentUser.value ?: return
        viewModelScope.launch {
            repository.addAddress(
                Address(
                    customerId = cust.id,
                    name = name,
                    addressLine = addressLine,
                    landmark = landmark,
                    area = area,
                    city = city,
                    pincode = pincode
                )
            )
            feedbackMessage.value = "Address saved!"
        }
    }

    fun removeAddress(id: Int) {
        viewModelScope.launch {
            repository.deleteAddress(id)
            feedbackMessage.value = "Address deleted"
        }
    }

    // --- UPI SCREENSHOT UPLOAD SIMULATION ---
    fun submitUpiPayment(amount: Double) {
        val cust = currentUser.value ?: return
        if (amount <= 0) {
            feedbackMessage.value = "Please enter a valid amount"
            return
        }
        viewModelScope.launch {
            // Saves screenshot file string with generic name
            repository.recordPayment(
                customerId = cust.id,
                amount = amount,
                method = "UPI",
                proofPath = "screenshot_${System.currentTimeMillis()}.png"
            )
            feedbackMessage.value = "Screenshot uploaded! Awaiting admin verification."
        }
    }

    // --- ADMIN CONTROLS ---

    fun adminApproveCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.updateCustomerStatus(customer.id, "APPROVED")
            feedbackMessage.value = "Approved ${customer.fullName}'s registration"
        }
    }

    fun adminRejectCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.updateCustomerStatus(customer.id, "REJECTED")
            feedbackMessage.value = "Rejected ${customer.fullName}'s registration"
        }
    }

    fun adminSaveProduct(product: Product) {
        viewModelScope.launch {
            repository.saveProduct(product)
            feedbackMessage.value = "Product saved!"
        }
    }

    fun adminDeleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            feedbackMessage.value = "Product removed from database"
        }
    }

    fun adminVerifyUpiPayment(payment: Payment, isApproved: Boolean) {
        viewModelScope.launch {
            if (isApproved) {
                repository.approvePayment(payment.id, payment.customerId, payment.amount)
                feedbackMessage.value = "Payment confirmed! Ledger updated."
            } else {
                repository.rejectPayment(payment.id)
                feedbackMessage.value = "Payment receipt rejected."
            }
            reloadCurrentUser()
        }
    }

    fun adminUpdateOrderStatus(orderId: Int, newStatus: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus)
            feedbackMessage.value = "Order status changed to $newStatus"
            reloadCurrentUser()
        }
    }

    fun adminRecordDirectCashPayment(customerId: Int, amount: Double) {
        viewModelScope.launch {
            repository.adjustCustomerBalance(
                customerId = customerId,
                adjustment = -amount, // Credits (negative balances reduction)
                description = "Cash Payment Received by Admin"
            )
            feedbackMessage.value = "Direct cash payment posted!"
        }
    }

    fun adminDebitAdjustment(customerId: Int, amount: Double, reason: String) {
        viewModelScope.launch {
            repository.adjustCustomerBalance(
                customerId = customerId,
                adjustment = amount, // Debits (positive)
                description = "Manual Debit Adjustment: $reason"
            )
            feedbackMessage.value = "Direct charge adjustments applied!"
        }
    }

    // --- EXPORT SCHEME (CSV & PDF Reports Simulation) ---
    fun exportReport(type: String): String {
        // Generates structural CSV layout details
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val csvBuilder = StringBuilder()
        csvBuilder.append("Manoj Nandini Dairy Business Report - ${dateFormat.format(Date())}\n\n")
        
        val custs = allCustomers.value
        val ords = allOrders.value
        val totalOutstanding = custs.sumOf { it.balance }
        
        csvBuilder.append("Total Registered Users: ${custs.size}\n")
        csvBuilder.append("Total Outstandings Ledger Sum: ₹${totalOutstanding}\n\n")
        
        csvBuilder.append("--- OUTSTANDING BALANCES ---\n")
        csvBuilder.append("Customer Name,Phone Number,Ledger Balance (INR),Status\n")
        for (c in custs) {
            csvBuilder.append("${c.fullName},${c.phoneNumber},₹${c.balance},${c.status}\n")
        }

        csvBuilder.append("\n--- LATEST SPREAD OF ORDER LOGS ---\n")
        csvBuilder.append("Order ID,Customer ID,Delivery Date,Slot,Total Amount (INR),Status\n")
        for (o in ords) {
            csvBuilder.append("${o.id},${o.customerId},${o.deliveryDate},${o.deliverySlot},₹${o.totalAmount},${o.status}\n")
        }

        val content = csvBuilder.toString()
        feedbackMessage.value = "Successfully generated Manoj Nandini Ledger ($type)!"
        return content
    }
}
