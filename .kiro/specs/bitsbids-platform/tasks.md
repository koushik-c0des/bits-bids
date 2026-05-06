# Implementation Plan: BITSbids Platform

## Overview

This plan implements the BITSbids student-to-student bidding platform as a full-stack application: React + Vite + JavaScript frontend, Spring Boot (Java 17+) backend, and PostgreSQL database. Tasks are ordered to build foundational layers first (project setup, data models, auth), then core features (listings, search, bidding, wallet), then supporting features (messaging, notifications, anonymity), and finally integration and wiring. Each task builds incrementally on previous work.

## Tasks

- [x] 1. Project scaffolding and infrastructure setup
  - [x] 1.1 Initialize Spring Boot backend project with Gradle, Java 17+, and required dependencies (Spring Web, Spring Security, Spring Data JPA, Flyway, jqwik, Testcontainers, jjwt, PostgreSQL driver)
    - Create project structure: `controllers/`, `services/`, `repositories/`, `models/`, `config/`, `security/`, `dto/`, `scheduler/`
    - Configure `application.yml` with environment-specific profiles (dev, staging, prod)
    - Add OpenAPI/Swagger dependency and configuration
    - _Requirements: 11.2, 11.3, 11.5, 11.6_

  - [x] 1.2 Initialize React + Vite frontend project with JavaScript (no TypeScript)
    - Set up project with Vite + React template (JavaScript)
    - Install dependencies: Axios, React Router, Zustand, Material UI (or Tailwind CSS), fast-check, Vitest, React Testing Library, MSW
    - Create directory structure: `components/`, `pages/`, `hooks/`, `services/`, `store/`, `utils/`
    - _Requirements: 11.1, 11.7_

  - [x] 1.3 Create Docker Compose configuration for local development
    - Define services: frontend (Vite dev), backend (Spring Boot), PostgreSQL
    - Configure networking, volumes, and environment variables
    - _Requirements: 11.4_

- [x] 2. Database schema and migrations
  - [x] 2.1 Create Flyway migration scripts for all database tables
    - Create migration for `users` table (id, bits_email, display_alias, created_at, updated_at)
    - Create migration for `wallets` table (id, user_id, balance as bigint, updated_at)
    - Create migration for `wallet_holds` table (id, wallet_id, bid_id, amount, status, created_at, updated_at)
    - Create migration for `product_listings` table (id, seller_id, title, description, category, asking_price, bidding_deadline, status, search_vector tsvector, created_at, updated_at)
    - Create migration for `media` table (id, listing_id, file_path, media_type, content_type, file_size, sort_order, created_at)
    - Create migration for `bids` table (id, listing_id, buyer_id, amount, status, created_at)
    - Create migration for `listing_aliases` table (id, user_id, listing_id, alias, created_at)
    - Create migration for `messages` table (id, listing_id, sender_id, recipient_id, content, personal_info_warning, created_at)
    - Create migration for `notifications` table (id, user_id, type, title, body, reference_id, is_read, created_at)
    - Create migration for `transactions` table (id, listing_id, buyer_id, seller_id, bid_id, amount, completed_at)
    - Add all indexes: GIN on search_vector, B-tree composites as specified in design
    - Add trigger to auto-update `search_vector` from title, description, and category on insert/update
    - _Requirements: 11.6_

  - [x] 2.2 Create JPA entity classes for all database tables
    - Create `User`, `Wallet`, `WalletHold`, `ProductListing`, `Media`, `Bid`, `ListingAlias`, `Message`, `Notification`, `Transaction` entities
    - Define relationships, enums for status fields (BidStatus, ListingStatus, WalletHoldStatus, MediaType, NotificationType)
    - _Requirements: 2.2, 8.6_

  - [x] 2.3 Create Spring Data JPA repositories for all entities
    - Create repository interfaces with custom query methods (e.g., findHighestBidByListingId, findActiveHoldsByWalletId, full-text search query)
    - _Requirements: 2.2_

- [x] 3. Checkpoint — Verify database setup
  - Ensure Flyway migrations run cleanly against PostgreSQL (via Testcontainers or Docker Compose), all entities map correctly, and repository queries compile. Ask the user if questions arise.

- [x] 4. Authentication and user provisioning
  - [x] 4.1 Implement JWT utility class for token issuance and validation
    - Create `JwtUtil` with methods: `generateToken(user)`, `validateToken(token)`, `extractClaims(token)`
    - Configure expiration period via application properties
    - _Requirements: 1.4_

  - [ ]* 4.2 Write property test for JWT claims correctness
    - **Property 2: JWT contains correct claims**
    - **Validates: Requirements 1.4**

  - [x] 4.3 Implement BITS email domain validation
    - Create validation logic in `AuthService` that accepts only BITS institutional email domains
    - Return `INVALID_EMAIL_DOMAIN` error for non-BITS emails
    - _Requirements: 1.5_

  - [ ]* 4.4 Write property test for BITS email domain validation
    - **Property 3: BITS email domain validation**
    - **Validates: Requirements 1.5**

  - [x] 4.5 Implement AuthService with SSO callback handling and user provisioning
    - Implement OAuth 2.0 callback handler that validates SSO response
    - Create or retrieve user on successful auth (idempotent provisioning)
    - Initialize wallet with configurable default BITScoin balance on first login
    - Issue JWT on successful authentication
    - _Requirements: 1.2, 1.3, 2.1_

  - [ ]* 4.6 Write property test for user provisioning idempotence
    - **Property 1: User provisioning is idempotent and initializes wallet**
    - **Validates: Requirements 1.3, 2.1**

  - [x] 4.7 Implement AuthController with login, callback, logout, and me endpoints
    - `GET /api/auth/login` — initiate SSO flow
    - `GET /api/auth/callback` — handle SSO callback, return JWT
    - `POST /api/auth/logout` — invalidate token
    - `GET /api/auth/me` — return current user profile
    - _Requirements: 1.1, 1.2, 1.6, 1.7_

  - [x] 4.8 Configure Spring Security with JWT filter and protected routes
    - Create `JwtAuthenticationFilter` that extracts and validates JWT from Authorization header
    - Configure `SecurityFilterChain` to protect all `/api/**` routes except auth endpoints
    - Handle 401 responses for missing/invalid tokens
    - _Requirements: 1.4_

  - [x] 4.9 Implement frontend AuthProvider and login page
    - Create `AuthProvider` context that stores JWT, provides login/logout methods
    - Create login page with "Sign in with BITS Email" button
    - Implement `ProtectedRoute` HOC that redirects unauthenticated users
    - Configure Axios interceptor to attach JWT and handle 401 redirects
    - _Requirements: 1.1, 1.7_

- [ ] 5. Checkpoint — Verify authentication flow
  - Ensure auth endpoints work end-to-end (mock SSO provider in tests), JWT issuance/validation works, and frontend login flow renders correctly. Ask the user if questions arise.

- [x] 6. Wallet and BITScoin management
  - [x] 6.1 Implement WalletService with hold, release, and transfer operations
    - Implement `placeHold(walletId, bidId, amount)` — atomic deduction with row-level locking, creates ACTIVE hold
    - Implement `releaseHold(holdId)` — returns held amount to wallet balance, marks hold RELEASED
    - Implement `transferHold(holdId, sellerWalletId)` — transfers held amount to seller, marks hold TRANSFERRED
    - Enforce non-negative balance constraint in all operations
    - _Requirements: 2.4, 2.5, 2.6, 8.2_

  - [ ]* 6.2 Write property test for wallet balance never negative
    - **Property 4: Wallet balance never negative**
    - **Validates: Requirements 2.4**

  - [ ]* 6.3 Write property test for wallet hold lifecycle
    - **Property 5: Wallet hold lifecycle preserves balance**
    - **Validates: Requirements 2.5, 2.6, 5.5**

  - [ ]* 6.4 Write property test for BITScoin conservation on transfer
    - **Property 18: BITScoin conservation on transfer**
    - **Validates: Requirements 8.2**

  - [x] 6.5 Implement UserService and wallet/profile API endpoints
    - `GET /api/users/profile` — return user profile with wallet balance, listings, bids
    - `GET /api/users/wallet` — return wallet balance and active holds
    - `GET /api/users/transactions` — return paginated transaction history
    - _Requirements: 2.2, 2.3_

  - [x] 6.6 Implement frontend ProfilePage with wallet display
    - Create `ProfilePage` component showing display alias, wallet balance, active listings, active bids, and transaction history
    - _Requirements: 2.3_

- [x] 7. Anonymity service
  - [x] 7.1 Implement AnonymityService for per-listing alias generation and identity reveal
    - Implement alias generation: `"Anon-" + SHA256(userId + listingId).substring(0, 6)`
    - Store aliases in `listing_aliases` table
    - Implement identity reveal logic for frozen bids (seller accepts winning bid)
    - Implement `ResponseBodyAdvice` to scan outgoing JSON and replace real identifiers with aliases for active listings
    - _Requirements: 6.1, 6.2, 6.4, 6.5_

  - [ ]* 7.2 Write property test for anonymity invariant
    - **Property 14: Anonymity invariant**
    - **Validates: Requirements 6.1, 6.2, 3.7, 7.2**

  - [ ]* 7.3 Write property test for identity reveal on bid acceptance
    - **Property 15: Identity reveal on bid acceptance**
    - **Validates: Requirements 6.4**

  - [ ]* 7.4 Write property test for cross-listing alias uniqueness
    - **Property 16: Cross-listing alias uniqueness**
    - **Validates: Requirements 6.5**

- [x] 8. Product listing creation and media upload
  - [x] 8.1 Implement MediaService for file upload validation and storage
    - Validate image uploads: JPEG, PNG, WebP formats, max 5 MB per image
    - Validate video uploads: MP4 format, max 50 MB, max 30 seconds duration
    - Store files to local filesystem (configurable to S3)
    - _Requirements: 3.3, 3.4_

  - [ ]* 8.2 Write property test for media upload validation
    - **Property 6: Media upload validation**
    - **Validates: Requirements 3.3, 3.4**

  - [x] 8.3 Implement ListingService with CRUD operations and deadline validation
    - Create listing with all required fields, associate with seller, generate search_vector
    - Validate bidding deadline is 1 hour to 30 days in the future
    - Support update/delete only before any bids are placed
    - _Requirements: 3.2, 3.6, 3.7_

  - [ ]* 8.4 Write property test for bidding deadline range validation
    - **Property 8: Bidding deadline range validation**
    - **Validates: Requirements 3.6**

  - [x] 8.5 Implement ListingController with all listing endpoints
    - `POST /api/listings` — create listing
    - `GET /api/listings/{id}` — get listing detail (anonymized)
    - `GET /api/listings` — search/browse with query, category, pagination
    - `PUT /api/listings/{id}` — update listing (seller only, pre-bid)
    - `DELETE /api/listings/{id}` — delete listing (seller only, pre-bid)
    - `POST /api/listings/{id}/media` — upload images/video
    - _Requirements: 3.1, 3.2, 3.7_

  - [x] 8.6 Implement frontend ListingForm component
    - Create multi-step form with fields: title, category dropdown, description, image uploads (1–10), optional video upload, asking price, bidding deadline picker
    - Implement client-side validation highlighting missing required fields
    - _Requirements: 3.1, 3.5, 3.8_

  - [ ]* 8.7 Write property test for listing form validation (frontend, fast-check)
    - **Property 7: Listing form validation reports all missing fields**
    - **Validates: Requirements 3.5**

  - [ ]* 8.8 Write property test for deadline validation (frontend, fast-check)
    - **Property 8: Bidding deadline range validation (frontend)**
    - **Validates: Requirements 3.6**

- [ ] 9. Checkpoint — Verify listings and media
  - Ensure listing CRUD works end-to-end, media upload validation rejects invalid files, deadline validation works, and the frontend form renders and validates correctly. Ask the user if questions arise.

- [x] 10. Search and discovery
  - [x] 10.1 Implement SearchService with PostgreSQL full-text search
    - Implement keyword search using `tsvector`/`tsquery` with GIN index
    - Implement category filtering
    - Implement relevance ranking (title/description matches rank higher)
    - Support pagination
    - _Requirements: 4.2, 4.3_

  - [ ]* 10.2 Write property test for category filter correctness
    - **Property 9: Category filter returns only matching listings**
    - **Validates: Requirements 4.3**

  - [ ]* 10.3 Write property test for search relevance ranking
    - **Property 10: Search relevance ranking**
    - **Validates: Requirements 4.2**

  - [x] 10.4 Implement frontend SearchBar, SearchResults, and ListingCard components
    - Create `SearchBar` with keyword input and category filter dropdown
    - Create `SearchResults` as paginated grid of `ListingCard` components
    - Create `ListingCard` showing primary image, title, current highest bid, asking price, time remaining
    - Responsive layout: single-column below 768px, grid above
    - Display "No results found" message with suggestions when empty
    - _Requirements: 4.1, 4.4, 4.6, 4.7_

  - [x] 10.5 Implement frontend ListingDetail page
    - Create `ListingDetail` with `ImageGallery` (swipeable), optional video player, full description, asking price, current highest bid, bid count, `CountdownTimer`, and `BidForm`
    - _Requirements: 4.5, 3.8, 5.9, 9.5_

- [x] 11. Bidding system
  - [x] 11.1 Implement BidService with bid validation, placement, and outbid handling
    - Validate bid amount > current highest bid and >= asking price
    - Validate buyer has sufficient available balance
    - Place wallet hold on bid amount
    - Release previous highest bidder's hold on outbid
    - Use `SELECT ... FOR UPDATE` on listing row to serialize concurrent bids
    - _Requirements: 5.1, 5.2, 5.3, 5.4, 5.5_

  - [ ]* 11.2 Write property test for bid amount validation
    - **Property 11: Bid amount validation**
    - **Validates: Requirements 5.1, 5.3**

  - [x] 11.3 Implement BidController with bid endpoints
    - `POST /api/listings/{id}/bids` — place a bid
    - `GET /api/listings/{id}/bids` — get anonymized bid history
    - `POST /api/listings/{id}/bids/accept` — seller accepts winning bid
    - `POST /api/listings/{id}/bids/reject` — seller rejects winning bid
    - _Requirements: 5.1, 8.1, 8.4_

  - [x] 11.4 Implement bid acceptance and rejection logic in BidService
    - Accept: transfer held BITScoin to seller, reveal identities, create transaction record, mark listing SOLD
    - Reject: release held BITScoin to buyer, mark listing UNSOLD
    - _Requirements: 8.1, 8.2, 8.3, 8.4, 8.6_

  - [ ]* 11.5 Write property test for bid resolution releases holds
    - **Property 19: Bid resolution releases holds**
    - **Validates: Requirements 8.4, 8.5**

  - [ ]* 11.6 Write property test for transaction record completeness
    - **Property 20: Transaction record completeness**
    - **Validates: Requirements 8.6**

  - [x] 11.7 Implement frontend BidForm and CountdownTimer components
    - Create `BidForm` with bid amount input, validation, and submission
    - Display error messages for insufficient balance, bid too low
    - Create `CountdownTimer` showing real-time countdown to deadline
    - _Requirements: 5.1, 5.3, 5.4, 5.9_

- [ ] 12. Checkpoint — Verify bidding flow
  - Ensure bid placement, outbid handling, wallet holds, bid acceptance/rejection, and transaction creation all work correctly. Ask the user if questions arise.

- [x] 13. Scheduled tasks and deadline enforcement
  - [x] 13.1 Implement SchedulerService for deadline polling and bid closure
    - Create `@Scheduled` job that polls for listings past their bidding deadline
    - Close bidding: mark highest bid as WINNING, notify seller and winning buyer
    - Handle no-bid case: mark listing as EXPIRED, notify seller
    - Implement 72-hour seller response timeout: auto-release holds, mark listing UNSOLD
    - Use `pg_advisory_lock` to prevent duplicate processing in multi-instance deployments
    - _Requirements: 5.6, 5.7, 5.8, 8.5_

  - [ ]* 13.2 Write property test for no bids accepted after deadline
    - **Property 12: No bids accepted after deadline**
    - **Validates: Requirements 5.6**

  - [ ]* 13.3 Write property test for highest bid wins on deadline closure
    - **Property 13: Highest bid wins on deadline closure**
    - **Validates: Requirements 5.7**

- [x] 14. Messaging system
  - [x] 14.1 Implement MessageService with message storage, delivery, and personal info detection
    - Store messages with sender/recipient, listing context
    - Detect personal information (email patterns, registered name) and flag with warning
    - Enforce anonymous aliases in message threads for active listings
    - _Requirements: 7.2, 7.3, 7.6, 7.7_

  - [ ]* 14.2 Write property test for personal information detection in messages
    - **Property 17: Personal information detection in messages**
    - **Validates: Requirements 7.7**

  - [x] 14.3 Implement MessageController with messaging endpoints
    - `POST /api/listings/{id}/messages` — send message
    - `GET /api/listings/{id}/messages` — get message thread
    - `GET /api/messages/threads` — get all threads for current user
    - _Requirements: 7.1, 7.3_

  - [x] 14.4 Implement frontend MessageThread component
    - Create chat-style interface with message timestamps and sender aliases
    - Add "Message Seller" button on listing detail page
    - Display notification badge on messaging icon for new messages
    - _Requirements: 7.1, 7.4, 7.5_

- [x] 15. Notification system
  - [x] 15.1 Implement NotificationService with notification creation and SSE broadcasting
    - Create notifications for events: OUTBID, BID_WON, BID_LOST, NEW_MESSAGE, FIRST_BID, LISTING_EXPIRED, DEADLINE_REACHED, ACCEPT_PROMPT
    - Implement SSE emitter for real-time push to connected clients
    - Track read/unread status
    - _Requirements: 10.1, 10.2, 10.3, 10.4_

  - [ ]* 15.2 Write property test for deadline notifications reach all bidders
    - **Property 21: Deadline notifications reach all bidders**
    - **Validates: Requirements 10.2**

  - [ ]* 15.3 Write property test for message notifications reach recipient
    - **Property 22: Message notifications reach recipient**
    - **Validates: Requirements 10.3**

  - [x] 15.4 Implement NotificationController with notification endpoints
    - `GET /api/notifications` — get paginated notifications
    - `PUT /api/notifications/{id}/read` — mark as read
    - `GET /api/notifications/stream` — SSE endpoint
    - _Requirements: 10.5_

  - [x] 15.5 Implement frontend NotificationPanel and SSE client
    - Create `NotificationPanel` dropdown accessible from navigation bar
    - Display unread notification count badge on notification icon
    - Connect SSE client for real-time notification updates
    - _Requirements: 10.5, 10.6_

- [ ] 16. Checkpoint — Verify messaging and notifications
  - Ensure messaging works with anonymity, personal info detection flags correctly, notifications are created for all events, and SSE delivers real-time updates. Ask the user if questions arise.

- [x] 17. Responsive UI and navigation
  - [x] 17.1 Implement responsive NavigationBar component
    - Top/side navigation bar for screens >= 768px
    - Bottom navigation bar for screens < 768px
    - Include links to: home/search, create listing, messages, notifications, profile
    - _Requirements: 9.1, 9.2, 9.3, 9.4_

  - [x] 17.2 Implement ImageGallery with touch gesture support
    - Create swipeable image gallery component for listing detail
    - Support touch gestures on mobile devices
    - Responsive sizing across breakpoints
    - _Requirements: 3.8, 9.5_

  - [x] 17.3 Apply responsive layout across all pages
    - Mobile-first CSS with breakpoints at 768px (tablet) and 1024px (desktop)
    - Single-column search results below 768px
    - Ensure all pages render correctly from 320px to 2560px
    - _Requirements: 9.1, 9.2, 9.6, 4.6_

- [x] 18. Error handling and global error infrastructure
  - [x] 18.1 Implement backend global error handler and consistent error response format
    - Create `@ControllerAdvice` global exception handler
    - Return consistent JSON error format: `{ error: { code, message, details, timestamp } }`
    - Map all error codes from design (INVALID_BID_AMOUNT, INSUFFICIENT_BALANCE, INVALID_EMAIL_DOMAIN, etc.)
    - _Requirements: 1.5, 1.6, 5.3, 5.4_

  - [x] 18.2 Implement frontend global error handling
    - Configure Axios interceptor for API error handling
    - 401 responses trigger redirect to login
    - Display toast notifications for network errors with retry option
    - Inline form validation error display
    - _Requirements: 1.1, 3.5, 5.3_

- [x] 19. Integration wiring and final assembly
  - [x] 19.1 Wire all frontend pages with React Router
    - Set up routes: `/login`, `/`, `/listings/new`, `/listings/:id`, `/profile`, `/messages`, `/messages/:listingId`
    - Wrap all routes in `AuthProvider` and `ProtectedRoute`
    - Connect Zustand store for global state (auth, notifications)
    - _Requirements: 1.1, 1.7_

  - [x] 19.2 Wire SSE client into frontend state management
    - Connect SSE stream to Zustand store for real-time notification and bid updates
    - Update notification badge count on new events
    - Update bid amounts on listing detail page in real-time
    - _Requirements: 10.5, 10.6, 5.9_

  - [x] 19.3 Configure Swagger/OpenAPI documentation for all backend endpoints
    - Add OpenAPI annotations to all controllers
    - Configure Swagger UI endpoint
    - _Requirements: 11.3_

- [ ] 20. Final checkpoint — Full integration verification
  - Ensure all tests pass, all endpoints are documented in Swagger, Docker Compose starts all services correctly, and the frontend communicates with the backend end-to-end. Ask the user if questions arise.

## Notes

- Tasks marked with `*` are optional and can be skipped for faster MVP delivery
- Each task references specific requirement acceptance criteria for traceability
- Property-based tests use jqwik (Java backend) and fast-check + Vitest (JavaScript frontend)
- Checkpoints at tasks 3, 5, 9, 12, 16, and 20 ensure incremental validation
- All wallet operations use database-level row locking to prevent race conditions
- The anonymity `ResponseBodyAdvice` filter is a cross-cutting concern wired in task 7 that affects all subsequent API responses
