# MyNotes — mini-market on Jetpack Compose

An educational Android app: a product catalog with search and category filter, product details, a shopping cart that is kept separately for each user, and registration and login. All data is stored locally in Room.

## New in this version

- **Products from the internet.** The "Из сети" button on the home screen opens a list of products loaded from a public REST API (`dummyjson.com`). The screen shows a loading indicator, an error message with a "Повторить" button, or the list of products.

## Stack

- Kotlin, Jetpack Compose, Material 3
- Navigation Compose (bottom navigation with three tabs; product, address, order and external product screens)
- ViewModel + StateFlow / Flow (`AndroidViewModel`, `stateIn`, `flatMapLatest`), collected with `collectAsStateWithLifecycle()` (`lifecycle-runtime-compose`)
- Kotlin coroutines for asynchronous work (`suspend` functions, `viewModelScope`, `Dispatchers.IO`)
- Retrofit 2.11.0 with Gson converter for the REST API
- Room (SQLite, `shop.db`, schema version 2 with a migration)
- Coil 3 for images

## Structure

```
com.example.mynotes
├── MainActivity.kt         — creates ViewModels, updates cart, addresses and orders when the user changes
├── MynotesApp.kt           — Application, Coil configuration
├── navigation/Routes.kt    — routes: home, cart, profile, product, addresses, address form, orders, order details, external products
├── ui/
│   ├── MainScaffold.kt     — Scaffold, bottom navigation, NavHost
│   ├── common/Common.kt    — shared composables: EmptyState, ConfirmDialog; price and date formatting
│   ├── home/HomeScreen.kt  — search, category chips, product list, "Из сети" button
│   ├── product/ProductScreen.kt
│   ├── cart/CartScreen.kt  — cart items, delivery address selection, checkout
│   ├── address/AddressesScreen.kt   — address list with edit and delete
│   ├── address/AddressFormScreen.kt — create and edit form with validation
│   ├── orders/OrdersScreen.kt       — order list
│   ├── orders/OrderDetailScreen.kt  — status timeline, items, payments, status actions
│   ├── external/ExternalProductsScreen.kt — products loaded from the API: loading, error, list
│   ├── profile/ProfileScreen.kt     — login, registration, profile, logout, links to addresses and orders
│   └── theme/              — colors, typography, theme
├── viewmodel/
│   ├── AuthViewModel.kt    — current user, login, register, logout
│   ├── CartViewModel.kt    — items, total, productIds, add, changeQty, checkout
│   ├── ProductViewModel.kt — products, categories, query, selectedCategory, setQuery, setCategory
│   ├── AddressViewModel.kt — addresses, save (with validation), delete
│   ├── OrderViewModel.kt   — orders, details of the selected order, pay, ship, deliver, cancel
│   └── ExternalProductsViewModel.kt — ApiUiState (Loading / Success / Error), load()
└── data/
    ├── AppDatabase.kt      — Room database, migration 1 → 2, seed data
    ├── OrderStatus.kt      — order statuses and their labels
    ├── entity/             — Product, Category, User, ShoppingCart, CartItem, UserAddress, Order, OrderItem, Payment, Review
    ├── dao/                — ProductDao, CartDao, UserDao, AddressDao, OrderDao (transactions)
    ├── remote/
    │   ├── RemoteModels.kt — ProductsResponse, RemoteProduct (API response data classes)
    │   └── ProductsApi.kt  — Retrofit interface and RemoteApi (client created once)
    └── repo/               — ProductRepository, CartRepository, AuthRepository, AddressRepository, OrderRepository,
                              ExternalProductRepository (API calls, mapping to ExternalProduct)
```

## How the app works

Data flows along the chain **Room → DAO → Repository → ViewModel → Composable**. For the API the chain is **Retrofit → Repository → ViewModel → Composable**: the database is not involved. User actions flow in the opposite direction: **Composable → ViewModel → Repository → DAO / API**.

- **Opening the screen.** The "Из сети" button navigates to `ExternalProductsScreen`. Its `ExternalProductsViewModel` starts loading in `init`, so the request is sent as soon as the screen opens.
- **Loading.** `ExternalProductRepository.fetchProducts()` runs the `suspend` call to `ProductsApi.getProducts(limit)` on `Dispatchers.IO`. The result is `Result<List<ExternalProduct>>`. `CancellationException` is rethrown, so cancelled requests are not treated as errors.
- **States.** The ViewModel exposes `StateFlow<ApiUiState>` with three states: `Loading` (spinner), `Success` (list of items, or an empty-list message), and `Error` (a readable message and a "Повторить" button). The screen only renders the state; it does not call Retrofit.
- **Error messages.** `IOException` gives "no connection", `HttpException` gives the server error code, and any other error gives a general message.
- **Retry.** `load()` cancels the previous request, sets the state to `Loading` and starts a new request. Pressing "Повторить" calls it.
- **Mapping.** `RemoteProduct` (the API format) is converted to `ExternalProduct` (the screen model) in the repository. A change in the API format affects only the data layer.
- **Data is not stored.** The products are not written to Room and are not connected to the local catalog or the cart.

## Running the app

1. On the repository page, click **Code → Download ZIP**.
2. Extract the archive.
3. In Android Studio, select **File → Open** and choose the extracted folder (the one containing `settings.gradle.kts`).
4. Wait for **Gradle Sync** to finish, select an emulator or device, and click **Run ▶** (`Shift + F10`).

On first launch, the `shop.db` database is created automatically and filled with four products and three categories. If you installed an earlier version, the database is upgraded automatically and existing data is kept.


## Limitations

- Payment is simulated: "Оплатить" marks the order as paid and creates a test payment record.
- Shipping is simulated: the courier step is a button.
- Orders can be cancelled only before payment. There is no refund flow.
- Delivery addresses are checked only for filled fields and a 6-digit index. The address itself is not verified.
- Data is stored only on the device; there is no own server.
- Products from the internet come from a public demo API (`dummyjson.com`). Its data can change or be unavailable, and the app needs an internet connection to show them.
- The external products list is not cached and not paginated: it always loads the first 30 products.
- Login uniqueness is checked in code, not by a database constraint.
- Passwords are hashed with SHA-256 without a salt; this is for educational purposes only.
- The `Review` table exists in the database, but reviews are not implemented.

## Screenshots

| Products from the internet | Error with retry | Products loading                                              |
|---|---|---------------------------------------------------------------|
| ![External products list](screenshots/external_products_list.png) | ![Error state](screenshots/external_products_error.png) | ![External products detail](screenshots/loading_products.png) |
