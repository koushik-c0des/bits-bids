# Design Document: BITSbids Platform

## Overview

BITSbids is a student-to-student bidding platform restricted to BITS students, built as a full-stack application with a React + Vite + JavaScript frontend and a Spring Boot (Java 17+) backend, backed by PostgreSQL. The platform enables students to list used products (electronics, books, sports items, etc.), discover listings via contextual search, place bids using a virtual currency (BITScoin), and communicate via anonymous messaging — all under a double-blind anonymity model that hides identities until a transaction is finalized.

### Key Design Decisions

1. **JWT-based stateless auth** — After BITS Email SSO (OAuth 2.0), the backend issues JWTs. This keeps the API stateless and horizontally scalable.
2. **PostgreSQL full-text search** — Rather than introducing Elasticsearch for an MVP, we use PostgreSQL's built-in `tsvector`/`tsquery` with GIN indexes for contextual search. This simplifies the stack while providing ranked relevance.
3. **Wallet holds via database transactions** — BITScoin holds/releases are implemented as atomic database operations with row-level locking to prevent double-spending and negative balances.
4. **Per-listing anonymous aliases** — Each user gets a unique alias per listing (e.g., "Bidder-7f3a") generated via a hash of (userId + listingId), ensuring cross-listing unlinkability.
5. **Server-Sent Events (SSE) for real-time updates** — Notifications and bid updates are pushed via SSE rather than WebSockets, reducing complexity while supporting real-time UX.
6. **Scheduled tasks for deadline enforcement** — A Spring `@Scheduled` job polls for expired listings and triggers bid closure, winner notification, and the 72-hour seller response timeout.

## Architecture

### High-Level Architecture

```mermaid
graph TB
    subgraph Frontend["Frontend (React + Vite + JavaScript)"]
        UI[UI Components]
        Router[React Router]
        State[State Management - Zustand]
        API[API Client - Axios]
        SSE[SSE Client]
    end

    subgraph Backend["Backend (Spring Boot - Java 17+)"]
        Controllers[REST Controllers]
        Services[Service Layer]
        Security[Spring Security + JWT]
        Scheduler[Scheduled Tasks]
        SSEEmitter[SSE Emitters]
        Search[Search Service]
    end

    subgraph Database["PostgreSQL"]
        Tables[(Tables)]
        FTS[Full-Text Search Index]
    end

    subgraph External["External Services"]
        SSO[BITS Email SSO Provider]
        FileStore[File Storage - Local/S3]
    end

    UI --> Router
    UI --> State
    State --> API
    UI --> SSE
    API --> Controllers
    SSE --> SSEEmitter
    Controllers --> Security
    Controllers --> Services
    Services --> Tables
    Services --> FTS
    Services --> FileStore
    Security --> SSO
    Scheduler --> Services
```

### Request Flow

```mermaid
sequenceDiagram
    participant B as Browser
    participant F as Frontend
    participant A as API Gateway
    participant S as Spring Boot
    participant DB as PostgreSQL

    B->>F: User action
    F->>A: HTTP request + JWT
    A->>S: Route to controller
    S->>S: Validate JWT
    S->>DB: Query/Mutate
    DB-->>S: Result
    S-->>F: JSON response
    F-->>B: Update UI
```

### Deployment Architecture

```mermaid
graph LR
    subgraph Docker Compose
        FE[Frontend Container<br/>Vite Dev / Nginx Prod]
        BE[Backend Container<br/>Spring Boot]
        DB[(PostgreSQL Container)]
    end

    FE -->|API calls| BE
    BE -->|JDBC| DB
```

## Components and Interfaces

### Frontend Components

| Component | Responsibility |
|---|---|
| `AuthProvider` | Manages SSO login flow, stores JWT, handles token refresh and logout |
| `ProtectedRoute` | HOC that redirects unauthenticated users to login |
| `ListingForm` | Multi-step form for creating product listings with media upload |
| `ListingCard` | Card component displaying listing summary in search results grid |
| `ListingDetail` | Full listing view with image gallery, video player, bid form, and countdown timer |
| `SearchBar` | Keyword search input with category filter dropdown |
| `SearchResults` | Paginated grid/list of `ListingCard` components, responsive layout |
| `BidForm` | Input for bid amount with validation and submission |
| `CountdownTimer` | Real-time countdown to bidding deadline |
| `MessageThread` | Chat-style messaging interface for buyer-seller communication |
| `NotificationPanel` | Dropdown panel showing notification list with unread badge |
| `ProfilePage` | User profile with wallet balance, active listings, bids, and transaction history |
| `NavigationBar` | Responsive nav — top/side on desktop, bottom bar on mobile |
| `ImageGallery` | Swipeable image gallery with touch gesture support |

### Backend API Endpoints

#### Authentication
| Method | Path | Description |
|---|---|---|
| `GET` | `/api/auth/login` | Initiates BITS Email SSO OAuth 2.0 flow |
| `GET` | `/api/auth/callback` | Handles SSO callback, issues JWT |
| `POST` | `/api/auth/logout` | Invalidates session token |
| `GET` | `/api/auth/me` | Returns current user profile |

#### Users & Wallets
| Method | Path | Description |
|---|---|---|
| `GET` | `/api/users/profile` | Get current user's profile, wallet, listings, bids |
| `GET` | `/api/users/wallet` | Get wallet balance and hold details |
| `GET` | `/api/users/transactions` | Get transaction history (paginated) |

#### Product Listings
| Method | Path | Description |
|---|---|---|
| `POST` | `/api/listings` | Create a new product listing |
| `GET` | `/api/listings/{id}` | Get listing detail (anonymized) |
| `GET` | `/api/listings` | Search/browse listings with query, category, pagination |
| `PUT` | `/api/listings/{id}` | Update a listing (seller only, before any bids) |
| `DELETE` | `/api/listings/{id}` | Delete a listing (seller only, before any bids) |
| `POST` | `/api/listings/{id}/media` | Upload images/video for a listing |

#### Bidding
| Method | Path | Description |
|---|---|---|
| `POST` | `/api/listings/{id}/bids` | Place a bid on a listing |
| `GET` | `/api/listings/{id}/bids` | Get bid history for a listing (anonymized) |
| `POST` | `/api/listings/{id}/bids/accept` | Seller accepts winning bid |
| `POST` | `/api/listings/{id}/bids/reject` | Seller rejects winning bid |

#### Messaging
| Method | Path | Description |
|---|---|---|
| `POST` | `/api/listings/{id}/messages` | Send a message in a listing's thread |
| `GET` | `/api/listings/{id}/messages` | Get message thread for a listing |
| `GET` | `/api/messages/threads` | Get all message threads for current user |

#### Notifications
| Method | Path | Description |
|---|---|---|
| `GET` | `/api/notifications` | Get notifications (paginated) |
| `PUT` | `/api/notifications/{id}/read` | Mark notification as read |
| `GET` | `/api/notifications/stream` | SSE endpoint for real-time notifications |

### Backend Service Layer

| Service | Responsibility |
|---|---|
| `AuthService` | SSO flow orchestration, JWT issuance/validation, user provisioning |
| `UserService` | Profile management, alias generation |
| `WalletService` | Balance queries, holds, releases, transfers — all within DB transactions |
| `ListingService` | CRUD for listings, media management, deadline validation |
| `SearchService` | Full-text search with PostgreSQL `tsvector`, category filtering, relevance ranking |
| `BidService` | Bid validation, placement, outbid handling, deadline closure |
| `AnonymityService` | Per-listing alias generation, identity reveal on freeze |
| `MessageService` | Message storage, delivery, personal info detection |
| `NotificationService` | Notification creation, SSE broadcasting, read status |
| `SchedulerService` | Deadline polling, auto-expiry, 72-hour timeout enforcement |
| `MediaService` | File upload validation (type, size, duration), storage |


## Data Models

### Entity-Relationship Diagram

```mermaid
erDiagram
    USER ||--o{ PRODUCT_LISTING : creates
    USER ||--o{ BID : places
    USER ||--|| WALLET : has
    USER ||--o{ NOTIFICATION : receives
    USER ||--o{ LISTING_ALIAS : "has per listing"
    PRODUCT_LISTING ||--o{ BID : receives
    PRODUCT_LISTING ||--o{ MEDIA : contains
    PRODUCT_LISTING ||--o{ MESSAGE : "has thread"
    PRODUCT_LISTING ||--o{ LISTING_ALIAS : "generates"
    BID ||--o| TRANSACTION : "results in"
    WALLET ||--o{ WALLET_HOLD : "has holds"

    USER {
        uuid id PK
        string bits_email UK
        string display_alias
        timestamp created_at
        timestamp updated_at
    }

    WALLET {
        uuid id PK
        uuid user_id FK
        bigint balance "in BITScoin cents"
        timestamp updated_at
    }

    WALLET_HOLD {
        uuid id PK
        uuid wallet_id FK
        uuid bid_id FK
        bigint amount
        string status "ACTIVE, RELEASED, TRANSFERRED"
        timestamp created_at
        timestamp updated_at
    }

    PRODUCT_LISTING {
        uuid id PK
        uuid seller_id FK
        string title
        text description
        string category
        bigint asking_price
        timestamp bidding_deadline
        string status "ACTIVE, CLOSED, SOLD, EXPIRED, UNSOLD"
        tsvector search_vector
        timestamp created_at
        timestamp updated_at
    }

    MEDIA {
        uuid id PK
        uuid listing_id FK
        string file_path
        string media_type "IMAGE, VIDEO"
        string content_type
        bigint file_size
        int sort_order
        timestamp created_at
    }

    BID {
        uuid id PK
        uuid listing_id FK
        uuid buyer_id FK
        bigint amount
        string status "ACTIVE, OUTBID, WINNING, ACCEPTED, REJECTED, EXPIRED"
        timestamp created_at
    }

    LISTING_ALIAS {
        uuid id PK
        uuid user_id FK
        uuid listing_id FK
        string alias
        timestamp created_at
    }

    MESSAGE {
        uuid id PK
        uuid listing_id FK
        uuid sender_id FK
        uuid recipient_id FK
        text content
        boolean personal_info_warning
        timestamp created_at
    }

    NOTIFICATION {
        uuid id PK
        uuid user_id FK
        string type "OUTBID, BID_WON, BID_LOST, NEW_MESSAGE, FIRST_BID, LISTING_EXPIRED, DEADLINE_REACHED, ACCEPT_PROMPT"
        string title
        text body
        uuid reference_id
        boolean is_read
        timestamp created_at
    }

    TRANSACTION {
        uuid id PK
        uuid listing_id FK
        uuid buyer_id FK
        uuid seller_id FK
        uuid bid_id FK
        bigint amount
        timestamp completed_at
    }
```

### Key Data Model Details

**Wallet Balance Representation**: Stored as `bigint` in "BITScoin cents" (smallest unit) to avoid floating-point precision issues. 1 BITScoin = 100 BITScoin cents.

**Search Vector**: The `search_vector` column on `PRODUCT_LISTING` is a PostgreSQL `tsvector` computed from `title`, `description`, and `category`. A GIN index on this column enables fast full-text search. Updated via a database trigger on insert/update.

**Alias Generation**: `LISTING_ALIAS` stores a unique alias per (user, listing) pair. The alias is generated as a deterministic hash: `"Anon-" + SHA256(userId + listingId).substring(0, 6)`. This ensures the same user gets the same alias within a listing but different aliases across listings.

**Bid Status Lifecycle**:
```mermaid
stateDiagram-v2
    [*] --> ACTIVE: Bid placed
    ACTIVE --> OUTBID: Higher bid placed
    ACTIVE --> WINNING: Deadline reached (highest)
    WINNING --> ACCEPTED: Seller accepts
    WINNING --> REJECTED: Seller rejects
    WINNING --> EXPIRED: 72h timeout
    OUTBID --> [*]
    ACCEPTED --> [*]
    REJECTED --> [*]
    EXPIRED --> [*]
```

**Listing Status Lifecycle**:
```mermaid
stateDiagram-v2
    [*] --> ACTIVE: Created
    ACTIVE --> CLOSED: Deadline reached (has bids)
    ACTIVE --> EXPIRED: Deadline reached (no bids)
    CLOSED --> SOLD: Seller accepts winning bid
    CLOSED --> UNSOLD: Seller rejects / 72h timeout
    SOLD --> [*]
    UNSOLD --> [*]
    EXPIRED --> [*]
```

### Database Indexes

| Table | Index | Type | Purpose |
|---|---|---|---|
| `product_listing` | `search_vector` | GIN | Full-text search |
| `product_listing` | `(category, status, bidding_deadline)` | B-tree | Category browsing + active listings |
| `product_listing` | `(seller_id, status)` | B-tree | Seller's listings lookup |
| `bid` | `(listing_id, amount DESC)` | B-tree | Highest bid lookup |
| `bid` | `(buyer_id, status)` | B-tree | Buyer's active bids |
| `wallet_hold` | `(wallet_id, status)` | B-tree | Active holds lookup |
| `listing_alias` | `(user_id, listing_id)` | Unique B-tree | Alias lookup |
| `message` | `(listing_id, created_at)` | B-tree | Thread message ordering |
| `notification` | `(user_id, is_read, created_at DESC)` | B-tree | Unread notifications |


## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system — essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Property 1: User provisioning is idempotent and initializes wallet

*For any* valid BITS email SSO response, processing the authentication callback multiple times with the same email SHALL always return the same user ID, and the first invocation SHALL create a wallet with the configured default BITScoin balance.

**Validates: Requirements 1.3, 2.1**

### Property 2: JWT contains correct claims

*For any* authenticated user, the issued JWT SHALL contain the correct user ID, BITS email, and an expiration timestamp that matches the configured expiration period.

**Validates: Requirements 1.4**

### Property 3: BITS email domain validation

*For any* email address, the authentication service SHALL accept it if and only if the domain matches the BITS institutional email domain. All non-BITS domains SHALL be rejected.

**Validates: Requirements 1.5**

### Property 4: Wallet balance never negative

*For any* sequence of wallet operations (holds, releases, transfers), a user's wallet balance SHALL never become negative at any point during or after the sequence.

**Validates: Requirements 2.4**

### Property 5: Wallet hold lifecycle preserves balance

*For any* valid bid placement, the buyer's available balance (balance minus active holds) SHALL decrease by exactly the bid amount. When the buyer is outbid, the hold SHALL be released and the available balance SHALL increase by exactly the held amount. At any point, only the current highest bidder on a listing SHALL have an active hold.

**Validates: Requirements 2.5, 2.6, 5.5**

### Property 6: Media upload validation

*For any* file upload, the system SHALL accept it if and only if: (a) for images, the format is JPEG, PNG, or WebP and the size is ≤ 5 MB; (b) for videos, the format is MP4, the size is ≤ 50 MB, and the duration is ≤ 30 seconds. All other files SHALL be rejected.

**Validates: Requirements 3.3, 3.4**

### Property 7: Listing form validation reports all missing fields

*For any* subset of required listing form fields that is incomplete, the validation SHALL produce an error message for each missing required field, and the set of reported missing fields SHALL exactly match the set of actually missing fields.

**Validates: Requirements 3.5**

### Property 8: Bidding deadline range validation

*For any* timestamp provided as a bidding deadline, the system SHALL accept it if and only if it is at least 1 hour in the future and no more than 30 days in the future.

**Validates: Requirements 3.6**

### Property 9: Category filter returns only matching listings

*For any* product category filter applied to a set of listings, every listing in the result set SHALL belong to the selected category, and every listing in the data set that belongs to that category and is active SHALL appear in the result set.

**Validates: Requirements 4.3**

### Property 10: Search relevance ranking

*For any* keyword search query and set of listings, listings whose title or description contains the query terms SHALL rank higher than listings that do not contain the query terms.

**Validates: Requirements 4.2**

### Property 11: Bid amount validation

*For any* bid submission, the system SHALL accept the bid if and only if: (a) the bid amount is strictly greater than the current highest bid, (b) the bid amount is greater than or equal to the asking price, and (c) the buyer's available wallet balance is sufficient to cover the bid amount.

**Validates: Requirements 5.1, 5.3**

### Property 12: No bids accepted after deadline

*For any* listing whose bidding deadline has passed, all bid submission attempts SHALL be rejected regardless of the bid amount or buyer's balance.

**Validates: Requirements 5.6**

### Property 13: Highest bid wins on deadline closure

*For any* listing with at least one bid that reaches its bidding deadline, the bid with the highest amount SHALL be marked as the winning bid.

**Validates: Requirements 5.7**

### Property 14: Anonymity invariant

*For any* active listing and any API response served to a user who is not the data subject, the response SHALL contain only the anonymous alias and SHALL never contain the real email address, display alias, or user ID of any other participant (seller or bidder).

**Validates: Requirements 6.1, 6.2, 3.7, 7.2**

### Property 15: Identity reveal on bid acceptance

*For any* frozen bid (seller accepts the winning bid), the API SHALL reveal the real display alias and BITS email of both the seller and the winning buyer to each other, and only to each other.

**Validates: Requirements 6.4**

### Property 16: Cross-listing alias uniqueness

*For any* user participating in multiple listings, the anonymous alias generated for that user SHALL be different for each listing, such that aliases cannot be correlated across listings.

**Validates: Requirements 6.5**

### Property 17: Personal information detection in messages

*For any* message containing a pattern matching an email address or a user's registered name, the system SHALL flag the message and issue a warning about compromising double-blind anonymity.

**Validates: Requirements 7.7**

### Property 18: BITScoin conservation on transfer

*For any* bid acceptance transaction, the total BITScoin across the buyer's and seller's wallets SHALL remain constant — the buyer's wallet SHALL decrease and the seller's wallet SHALL increase by exactly the bid amount.

**Validates: Requirements 8.2**

### Property 19: Bid resolution releases holds

*For any* bid that is resolved (seller rejects, or 72-hour timeout expires), the held BITScoin SHALL be released back to the buyer's wallet, and the listing SHALL be marked as unsold or expired respectively.

**Validates: Requirements 8.4, 8.5**

### Property 20: Transaction record completeness

*For any* completed transaction, the transaction record SHALL contain the listing ID, buyer ID, seller ID, final bid amount, and completion timestamp, and all values SHALL match the original bid and listing data.

**Validates: Requirements 8.6**

### Property 21: Deadline notifications reach all bidders

*For any* listing that reaches its bidding deadline with N distinct bidders, the system SHALL create exactly N notifications — one for each bidder.

**Validates: Requirements 10.2**

### Property 22: Message notifications reach recipient

*For any* message sent in a message thread, the system SHALL create exactly one notification for the recipient user.

**Validates: Requirements 10.3**


## Error Handling

### Backend Error Strategy

All API errors follow a consistent JSON response format:

```json
{
  "error": {
    "code": "INSUFFICIENT_BALANCE",
    "message": "Your BITScoin balance is insufficient for this bid.",
    "details": { "available": 500, "required": 750 },
    "timestamp": "2024-01-15T10:30:00Z"
  }
}
```

| HTTP Status | Error Code | Trigger |
|---|---|---|
| 400 | `INVALID_BID_AMOUNT` | Bid ≤ current highest or < asking price |
| 400 | `INVALID_DEADLINE` | Deadline < 1 hour or > 30 days from now |
| 400 | `MISSING_REQUIRED_FIELDS` | Listing form missing required fields |
| 400 | `INVALID_MEDIA_TYPE` | Unsupported file format |
| 400 | `MEDIA_TOO_LARGE` | File exceeds size limit |
| 400 | `VIDEO_TOO_LONG` | Video exceeds 30-second duration |
| 401 | `UNAUTHORIZED` | Missing or invalid JWT |
| 401 | `INVALID_EMAIL_DOMAIN` | Non-BITS email used for authentication |
| 403 | `FORBIDDEN` | User attempting action they don't own (e.g., accept bid on another's listing) |
| 403 | `BIDDING_CLOSED` | Bid attempt on listing past deadline |
| 404 | `LISTING_NOT_FOUND` | Listing ID doesn't exist |
| 404 | `THREAD_NOT_FOUND` | Message thread doesn't exist |
| 409 | `INSUFFICIENT_BALANCE` | Bid amount exceeds available wallet balance |
| 409 | `ALREADY_OUTBID` | Concurrent bid placed; current highest changed |
| 500 | `SSO_PROVIDER_ERROR` | BITS SSO provider returned an error |
| 500 | `INTERNAL_ERROR` | Unexpected server error |

### Concurrency and Race Conditions

- **Bid placement**: Uses `SELECT ... FOR UPDATE` on the listing row to serialize concurrent bids. If two bids arrive simultaneously, one will succeed and the other will receive `ALREADY_OUTBID`.
- **Wallet operations**: All hold/release/transfer operations run within a serializable database transaction with row-level locking on the wallet row.
- **Deadline closure**: The scheduler acquires a distributed lock (via `pg_advisory_lock`) before processing deadline closures to prevent duplicate processing in multi-instance deployments.

### Frontend Error Handling

- API errors are caught by an Axios interceptor and dispatched to a global error handler.
- 401 responses trigger automatic redirect to the login page.
- Form validation errors are displayed inline next to the relevant field.
- Network errors display a toast notification with a retry option.
- Optimistic UI updates are rolled back on API failure.

### Anonymity Breach Prevention

- The `AnonymityService` acts as a mandatory filter on all API responses involving user data. No controller can bypass it.
- A Spring `ResponseBodyAdvice` implementation scans outgoing JSON for real user identifiers and replaces them with aliases when the listing is active.
- The personal info detection in messaging uses regex patterns for email addresses and a check against the sender's registered name.

## Testing Strategy

### Testing Approach

The testing strategy uses a dual approach:

1. **Property-based tests** — Verify universal correctness properties (22 properties defined above) using randomized inputs across 100+ iterations each.
2. **Unit tests** — Verify specific examples, edge cases, integration points, and UI rendering.

### Property-Based Testing

**Library**: [jqwik](https://jqwik.net/) for Java (Spring Boot backend), [fast-check](https://github.com/dubzzz/fast-check) for JavaScript (React frontend).

**Configuration**:
- Minimum 100 iterations per property test
- Each test tagged with: `Feature: bitsbids-platform, Property {number}: {property_text}`
- Custom generators for domain objects: `User`, `Wallet`, `Listing`, `Bid`, `Message`

**Backend Property Tests (jqwik)**:
| Property | Test Class | Key Generators |
|---|---|---|
| P1: User provisioning idempotence | `AuthServicePropertyTest` | Random BITS emails |
| P2: JWT claims correctness | `JwtServicePropertyTest` | Random users, expiration configs |
| P3: Email domain validation | `EmailValidationPropertyTest` | Random email addresses (BITS and non-BITS domains) |
| P4: Wallet balance non-negative | `WalletServicePropertyTest` | Random operation sequences (hold, release, transfer) |
| P5: Wallet hold lifecycle | `WalletHoldPropertyTest` | Random bid sequences with outbids |
| P6: Media upload validation | `MediaValidationPropertyTest` | Random file metadata (type, size, duration) |
| P7: Listing form validation | `ListingValidationPropertyTest` | Random subsets of required fields |
| P8: Deadline range validation | `DeadlineValidationPropertyTest` | Random timestamps |
| P9: Category filter correctness | `SearchServicePropertyTest` | Random listings and category filters |
| P10: Search relevance ranking | `SearchRankingPropertyTest` | Random listings and queries |
| P11: Bid amount validation | `BidValidationPropertyTest` | Random (amount, highest, asking, balance) tuples |
| P12: No bids after deadline | `BidDeadlinePropertyTest` | Random expired listings and bid attempts |
| P13: Highest bid wins | `BidClosurePropertyTest` | Random listings with bid histories |
| P14: Anonymity invariant | `AnonymityServicePropertyTest` | Random listings, users, API responses |
| P15: Identity reveal on freeze | `IdentityRevealPropertyTest` | Random seller/buyer pairs, frozen bids |
| P16: Cross-listing alias uniqueness | `AliasUniquenessPropertyTest` | Random users across multiple listings |
| P17: Personal info detection | `MessageFilterPropertyTest` | Random messages with/without email patterns and names |
| P18: BITScoin conservation | `TransferPropertyTest` | Random bid amounts, wallet balances |
| P19: Bid resolution releases holds | `BidResolutionPropertyTest` | Random rejections and timeouts |
| P20: Transaction record completeness | `TransactionRecordPropertyTest` | Random completed transactions |
| P21: Deadline notifications | `NotificationPropertyTest` | Random listings with N bidders |
| P22: Message notifications | `MessageNotificationPropertyTest` | Random messages |

**Frontend Property Tests (fast-check)**:
| Property | Test File | Key Generators |
|---|---|---|
| P7: Form validation | `ListingForm.property.test.js` | Random field subsets |
| P8: Deadline validation | `DeadlineInput.property.test.js` | Random dates |

### Unit Tests

| Area | Focus | Examples |
|---|---|---|
| Auth flow | SSO callback handling, logout | Successful login, failed SSO, non-BITS email rejection |
| Listing CRUD | Create, read, update, delete | Valid listing creation, missing fields, media limits |
| Bid lifecycle | Place, outbid, close, accept, reject | First bid, outbid sequence, deadline closure |
| Wallet ops | Hold, release, transfer | Exact amount deduction, release on outbid |
| Anonymity | Alias generation, identity reveal | Alias format, reveal after freeze, no leak before freeze |
| Messaging | Send, receive, personal info filter | Message delivery, email detection in content |
| Notifications | Creation on events | Outbid notification, deadline notification |
| UI components | Rendering, interaction | Search bar, listing card, countdown timer, responsive nav |

### Integration Tests

| Area | Focus |
|---|---|
| SSO flow | End-to-end OAuth callback with mock provider |
| Search | Full-text search with PostgreSQL `tsvector` |
| File upload | Image/video upload to storage |
| SSE notifications | Real-time notification delivery |
| Deadline scheduler | Scheduled job triggers bid closure |
| Database migrations | Flyway migrations apply cleanly |

### Test Environment

- **Backend**: JUnit 5 + jqwik, Testcontainers for PostgreSQL, MockMvc for controller tests
- **Frontend**: Vitest + React Testing Library + fast-check (JavaScript), MSW for API mocking
- **CI**: All property tests and unit tests run on every PR; integration tests run on merge to main
