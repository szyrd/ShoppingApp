# ShopEase — Android Shopping App

A fully-functional **Android** shopping app in **Kotlin** demonstrating a complete e-commerce flow with REST API integration, bank card payment processing, user profile, and session management.

---

## App Flow

```
Login ──► Browse Products (API) ──► Product Details ──► Add to Cart
               │                              │                │
      Category Chip Filter              Profile (menu)    Shopping Cart
               │                              │                │
               └──────────────────────────────┴────────────────┘
                                                            │
                                                   Checkout Form
                                                     (Address)
                                                            │
                                         ┌──────────────────┴──────────────────┐
                                         │                                     │
                               💳 Card Payment                        💵 Cash on Delivery
                                         │                                     │
                              Luhn + API validation                   Save Order → Room
                                         │
                              Save Order + TxnID
                                         │
                                    My Orders ──► Write Review

Profile ──► Account info (username, email) ──► Order History
         └── Sign Out ──► Login (clears session + back stack)
```

---

## Requirements

| Requirement | Value |
|-------------|-------|
| Android Studio | Hedgehog or newer |
| JDK | 11 |
| `compileSdk` | 35 |
| `minSdk` | 24 (Android 7.0) |
| AGP | 8.7.3 · Kotlin 2.0 |

---

## Getting Started

```bash
./gradlew :app:installDebug
```

Or open the project in Android Studio and run on an emulator or device (API 24+).

### Demo Credentials

| Username | Password |
|----------|----------|
| `demo`   | `demo`   |
| `admin`  | `admin`  |

Or sign up with any username/email/password (≥ 4 characters).

### Test Card

| Field | Value |
|-------|-------|
| Card Number | `4111 1111 1111 1111` (Visa) |
| Expiry | `12/30` |
| CVV | `123` |
| Name | Any name |

Any valid Luhn card number works. Offline fallback auto-approves if the API is unreachable.

---

## Features

### Product catalog

- Loads products from **[fakestoreapi.com](https://fakestoreapi.com)** via Retrofit; falls back to bundled `products.json` when offline
- Results are cached in **Room** so all screens share the same product data
- Category filter chips on the home screen (from local `categories.json`)

### Shopping cart

- Add to cart from list or product details (upsert: increments quantity if product already in cart)
- Cart resolves product **names, images, and prices** from the Room `products` table (same source as the product list)
- Empty state, quantity controls, order total, clear cart, proceed to checkout

### Checkout & payment

- Shipping address form with validation
- Payment method: **Credit / Debit Card** or **Cash on Delivery**
- Card flow: dedicated screen with live card preview, Luhn validation, and mock API payment via `POST /carts`
- Cash flow: saves order directly to Room and clears cart

### Profile & session

- **Profile** icon in the main screen action bar (`menu_main.xml`)
- `ProfileActivity`: avatar initial, username, email, link to order history
- **Sign Out**: clears `UserRepository` session and returns to login with a fresh task stack (Back cannot return to the main screen)

---

## REST API Integration

The app uses **[fakestoreapi.com](https://fakestoreapi.com)** via **Retrofit 2** + **OkHttp** with a JSON logging interceptor.

### Endpoints used

| Method | Endpoint | Used by |
|--------|----------|---------|
| `GET` | `/products?limit=20` | `MainActivity` — loads product catalog |
| `GET` | `/products/categories` | Available for category fetching |
| `POST` | `/carts` | `PaymentProcessor` — submits order cart as payment confirmation |

### API-first strategy in `ProductRepository`

```
loadProducts()
  └─► try: GET fakestoreapi.com/products  ──► cache to Room  ──► return
       catch: read products.json (bundled asset)  ──► cache to Room  ──► return
```

Products are always available offline after the first successful load.

### Single source of truth for product data

| Screen | Product lookup |
|--------|----------------|
| `MainActivity` | `ProductRepository.loadProducts()` → Room |
| `CartActivity` | `productDao.getAllProducts()` (JSON fallback only if Room is empty) |
| `OrderActivity` | `productDao.getAllProducts()` for line-item prices |

This prevents cart/checkout from showing different products than the list when the API catalog and local `products.json` use the same IDs but different names.

### Network Security

- `INTERNET` permission declared in manifest
- `res/xml/network_security_config.xml` allows HTTP cleartext for demo image CDN (`dummyimage.com`)
- OkHttp `HttpLoggingInterceptor` with `BODY` level for debugging

---

## Bank Card Payment

Implemented in `CardPaymentActivity` and `PaymentProcessor`.

### UI features

- **Live card preview** — card number, cardholder name, expiry update in real time as user types
- **Card type detection** — automatically shows VISA / MASTERCARD / AMEX / DISCOVER from first digits
- **Card number auto-format** — inserts spaces every 4 digits (AMEX: 4-6-5 format)
- **Expiry auto-format** — auto-inserts `/` after month digits

### Validation (before any network call)

1. **Luhn algorithm** — digit checksum
2. **Expiry date** — `MM/YY` format, must be a future month
3. **CVV length** — 3 digits (Visa/MC/Discover) or 4 digits (Amex)
4. **Cardholder name** — non-empty

### Payment flow

```
validateCard() [local]
    │
    ▼
PaymentProcessor.processPayment()  [Dispatchers.IO]
    │
    └─► POST fakestoreapi.com/carts  (Retrofit)
          ├─ 2xx → PaymentResult(success=true, transactionId="TXN-N")
          ├─ 4xx/5xx → PaymentResult(success=false, error)
          └─ IOException → offline fallback → PaymentResult(success=true, transactionId="TXN-OFFLINE-N")
    │
    ▼
On success: Order saved to Room + cart cleared + navigate to My Orders
On failure: toast error, allow retry
```

---

## Architecture

```
app/src/main/java/com/example/shoppingapp/
├── ui/
│   ├── LoginActivity.kt              # Launcher; session state in UserRepository
│   ├── SignUpActivity.kt             # Registration
│   ├── ProductDetailsActivity.kt     # Full product + add-to-cart (upsert)
│   ├── ProfileActivity.kt            # Account info, order history, sign out
│   ├── CardPaymentActivity.kt        # Bank card form + payment processing
│   ├── OrderListActivity.kt          # All orders from Room
│   └── theme/
│       └── CartActivity.kt           # Cart management + checkout entry
├── MainActivity.kt                   # Products + category chips + profile menu
├── OrderActivity.kt                  # Checkout form + payment method selection
├── OrderHistoryActivity.kt           # Alternate order history
├── ReviewActivity.kt                 # Star rating + comments
├── adapters/                         # RecyclerView adapters (Product/Cart/Order/OrderItem)
└── data/
    ├── api/
    │   ├── ApiService.kt             # Retrofit interface (GET products, POST carts)
    │   ├── RetrofitClient.kt         # OkHttp + Retrofit singleton
    │   ├── FakeStoreProductDto.kt    # DTO + toProduct() mapper
    │   └── OrderCartRequest.kt       # POST /carts request/response models
    ├── PaymentProcessor.kt           # Luhn + card type + Retrofit payment call
    ├── AppDatabase.kt                # Room v2: Product, CartItem, Order
    ├── ProductRepository.kt          # API-first + JSON fallback
    ├── CategoryRepository.kt         # Local JSON (with duplicate guard)
    ├── UserRepository.kt             # In-memory auth + session state
    └── ...                           # Entities, DAOs, other repositories

app/src/main/res/
├── menu/menu_main.xml                # Profile action on main screen
└── layout/activity_profile.xml       # Profile screen layout
```

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Kotlin 2.x |
| UI | XML + Material Components 1.12 |
| Networking | **Retrofit 2.11** + **OkHttp 4.12** + `logging-interceptor` |
| JSON (API) | **Gson** (Retrofit converter) |
| JSON (assets) | **kotlinx.serialization 1.7.3** |
| Local DB | **Room 2.6.1** |
| Image loading | **Glide 4.16** |
| Async | **Kotlin Coroutines** + `lifecycleScope` |
| DI | Manual singletons (Repository pattern) |

---

## Testing Guide

### 1. Login & profile

1. Sign in with `demo` / `demo`
2. On the product screen, tap the **profile** icon in the action bar
3. Confirm username and email are shown
4. Tap **Sign Out** — you should return to login; pressing Back must not reopen the product screen

### 2. Cart consistency

1. After login, wait for products to load (API or offline JSON)
2. Add a product from the list — note its name
3. Open the cart — the same product name, image, and price should appear
4. Proceed to checkout — totals should match the cart

### 3. Button layout

1. Open **Shopping Cart** and **Checkout**
2. Primary buttons (“Proceed to Checkout”, “Place Order”) should show full label text with no vertical clipping

### 4. Card payment

1. Add items to cart → **Proceed to Checkout**
2. Fill address fields → select **Credit / Debit Card** → place order
3. Use test card `4111 1111 1111 1111`, expiry `12/30`, CVV `123`
4. Confirm success and order appears under **My Orders**

---

## Bug Fixes & Improvements

| Issue | Fix |
|-------|-----|
| Missing `INTERNET` permission → no network | Added to manifest |
| HTTP images blocked on API 28+ | `network_security_config.xml` with cleartext |
| Retrofit declared but never used | Full API layer with service, client, DTOs |
| No payment processing | `CardPaymentActivity` + `PaymentProcessor` |
| Checkout had no payment flow | Card / Cash selection in `OrderActivity` |
| Duplicate cart rows for same product | Cart upsert via `getCartItemByProductId` |
| Raw `CoroutineScope` leaked after destroy | All activities use `lifecycleScope` |
| `getParcelableExtra` deprecated on API 33+ | `Build.VERSION.SDK_INT` compat wrapper |
| `ProductDetailsActivity` not in manifest | Registered as `.ui.ProductDetailsActivity` |
| **Cart showed wrong products** | `CartActivity` loads products from **Room**, not `products.json` alone |
| **Button text clipped (half visible)** | Removed conflicting `paddingTop/Bottom` on button styles; `minHeight` 56dp |
| **No profile or logout** | `ProfileActivity` + profile menu on `MainActivity` + sign-out clears session |

---

## App Info

| Field | Value |
|-------|-------|
| `applicationId` | `com.example.shoppingapp` |
| `versionName` | `1.0` |
| REST API | `https://fakestoreapi.com/` |
