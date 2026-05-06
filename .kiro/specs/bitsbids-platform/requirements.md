# Requirements Document

## Introduction

BITSbids is a full-stack web application (React + Vite frontend, Spring Boot backend) that provides a student-to-student bidding platform for selling used products such as electronic gadgets, books, and sports items. Access is restricted to BITS students via BITS email SSO. The platform uses a virtual currency called BITScoin for all bidding transactions. Sellers and buyers remain anonymous (double-blind) until a bid is frozen. Every registered user can act as both a buyer and a seller. The application is responsive and works on both desktop and mobile browsers.

## Glossary

- **Platform**: The BITSbids web application comprising the Frontend and the Backend
- **Frontend**: The React + Vite single-page application that renders the user interface
- **Backend**: The Spring Boot REST API server that handles business logic, data persistence, and authentication
- **User**: A BITS student who has authenticated via BITS email SSO; every User can act as both a Buyer and a Seller
- **Seller**: A User who creates a Product_Listing to sell a used product
- **Buyer**: A User who places a Bid on a Product_Listing
- **Product_Listing**: A listing created by a Seller containing images, an optional video clip, a text description, an asking price in BITScoin, a product category, and a bidding deadline
- **Bid**: An offer placed by a Buyer on a Product_Listing, denominated in BITScoin
- **BITScoin**: The virtual currency used for all bidding transactions on the Platform
- **Bidding_Deadline**: The date and time after which no new Bids can be placed on a Product_Listing
- **Frozen_Bid**: The state of a Bid after the Bidding_Deadline has passed and the Seller has accepted the winning Bid, at which point identities are revealed
- **Double_Blind**: The anonymity mechanism where neither the Seller nor the Buyer can see personal details or names of the other party until the Bid is frozen
- **BITS_Email_SSO**: The single sign-on authentication mechanism using BITS institutional email addresses
- **Search_Engine**: The component of the Backend that indexes and retrieves Product_Listings based on keyword and contextual relevance
- **Message_Thread**: A private conversation between a Buyer and a Seller regarding a specific Product_Listing, conducted under Double_Blind anonymity
- **Product_Category**: A classification label for a Product_Listing (e.g., Electronics, Books, Sports, Furniture, Clothing, Other)
- **Wallet**: The BITScoin balance associated with a User account

## Requirements

### Requirement 1: BITS Email SSO Authentication

**User Story:** As a BITS student, I want to log in using my BITS institutional email, so that only verified BITS students can access the Platform.

#### Acceptance Criteria

1. WHEN a visitor navigates to the Platform login page, THE Frontend SHALL display a "Sign in with BITS Email" button as the sole authentication method
2. WHEN a visitor clicks the sign-in button, THE Backend SHALL initiate an OAuth 2.0 / SAML SSO flow with the BITS email identity provider
3. WHEN the BITS_Email_SSO provider returns a successful authentication response, THE Backend SHALL create a new User account if one does not exist, or retrieve the existing User account
4. WHEN the BITS_Email_SSO provider returns a successful authentication response, THE Backend SHALL issue a JWT session token to the Frontend with a configurable expiration period
5. IF a visitor attempts to authenticate with a non-BITS email domain, THEN THE Backend SHALL reject the authentication and return an error message stating "Only BITS email addresses are allowed"
6. IF the BITS_Email_SSO provider returns an authentication failure, THEN THE Backend SHALL return an error message describing the failure reason to the Frontend
7. WHEN a User clicks the logout button, THE Backend SHALL invalidate the session token and THE Frontend SHALL redirect the User to the login page

### Requirement 2: User Profile and Wallet Management

**User Story:** As a User, I want to have a profile with a BITScoin wallet, so that I can participate in buying and selling on the Platform.

#### Acceptance Criteria

1. WHEN a new User account is created after SSO authentication, THE Backend SHALL initialize a Wallet with a configurable default BITScoin balance
2. THE Backend SHALL store each User profile with the following fields: unique user identifier, BITS email address, display alias (auto-generated, anonymous), Wallet balance, account creation timestamp, and list of Product_Listings created
3. WHEN a User navigates to the profile page, THE Frontend SHALL display the User's display alias, Wallet balance, active Product_Listings, active Bids, and transaction history
4. THE Backend SHALL ensure that a User's Wallet balance never becomes negative
5. WHEN a User places a Bid, THE Backend SHALL place a hold on the Bid amount from the User's Wallet balance
6. IF a User is outbid on a Product_Listing, THEN THE Backend SHALL release the held BITScoin amount back to the User's Wallet

### Requirement 3: Product Listing Creation

**User Story:** As a Seller, I want to create a product listing with images, description, and asking price, so that Buyers can discover and bid on my product.

#### Acceptance Criteria

1. WHEN a User navigates to the "Create Listing" page, THE Frontend SHALL display a form with fields for: product title, Product_Category selection, text description, image uploads (minimum 1, maximum 10), optional video clip upload, asking price in BITScoin, and Bidding_Deadline selection
2. WHEN a Seller submits a valid Product_Listing form, THE Backend SHALL store the Product_Listing and make it searchable within 5 seconds
3. THE Backend SHALL accept image uploads in JPEG, PNG, and WebP formats with a maximum file size of 5 MB per image
4. WHERE video clip upload is enabled, THE Backend SHALL accept video uploads in MP4 format with a maximum file size of 50 MB and a maximum duration of 30 seconds
5. IF a Seller submits a Product_Listing form with missing required fields, THEN THE Frontend SHALL highlight the missing fields and display a validation error message for each
6. WHEN a Seller sets a Bidding_Deadline, THE Backend SHALL validate that the deadline is at least 1 hour in the future and no more than 30 days in the future
7. WHEN a Product_Listing is created, THE Backend SHALL associate the listing with the Seller's User account without exposing the Seller's identity to Buyers
8. THE Frontend SHALL display uploaded images in a responsive gallery with swipe support on mobile devices

### Requirement 4: Product Search and Discovery

**User Story:** As a Buyer, I want to search for products by keyword and browse by category, so that I can find items I want to bid on.

#### Acceptance Criteria

1. THE Frontend SHALL display a search bar on the main page that accepts keyword queries
2. WHEN a Buyer submits a search query, THE Search_Engine SHALL return Product_Listings ranked by contextual relevance to the query, considering the product title, description, and Product_Category
3. WHEN a Buyer selects a Product_Category filter, THE Search_Engine SHALL return only Product_Listings matching the selected category
4. THE Frontend SHALL display search results as a paginated grid of Product_Listing cards, each showing the primary image, product title, current highest Bid, asking price, and time remaining until Bidding_Deadline
5. WHEN a Buyer opens a Product_Listing detail page, THE Frontend SHALL display all images in a gallery, the optional video clip, the full description, the asking price, the current highest Bid amount, the number of Bids placed, and the time remaining until Bidding_Deadline
6. THE Frontend SHALL adapt the search results layout to a single-column view on screens narrower than 768 pixels
7. IF a search query returns no matching Product_Listings, THEN THE Frontend SHALL display a "No results found" message with suggestions to broaden the search

### Requirement 5: Bidding on Products

**User Story:** As a Buyer, I want to place bids on products using BITScoin, so that I can compete to purchase items I want.

#### Acceptance Criteria

1. WHEN a Buyer enters a Bid amount on a Product_Listing detail page and submits the Bid, THE Backend SHALL validate that the Bid amount is greater than the current highest Bid and greater than or equal to the asking price
2. WHEN a valid Bid is submitted, THE Backend SHALL deduct the Bid amount from the Buyer's Wallet as a hold and record the Bid with a timestamp
3. IF a Buyer submits a Bid amount that exceeds the Buyer's available Wallet balance, THEN THE Backend SHALL reject the Bid and THE Frontend SHALL display an "Insufficient BITScoin balance" error message
4. IF a Buyer submits a Bid amount that is less than or equal to the current highest Bid, THEN THE Backend SHALL reject the Bid and THE Frontend SHALL display the current highest Bid amount
5. WHEN a new highest Bid is placed, THE Backend SHALL release the previously held BITScoin from the previous highest Bidder's Wallet
6. WHEN the Bidding_Deadline for a Product_Listing is reached, THE Backend SHALL close bidding and prevent any new Bids on that Product_Listing
7. WHEN the Bidding_Deadline is reached and at least one Bid exists, THE Backend SHALL mark the highest Bid as the winning Bid and notify both the Seller and the winning Buyer
8. IF the Bidding_Deadline is reached and no Bids have been placed, THEN THE Backend SHALL mark the Product_Listing as expired and notify the Seller
9. THE Frontend SHALL display a real-time countdown timer showing the time remaining until the Bidding_Deadline on each Product_Listing detail page

### Requirement 6: Double-Blind Anonymity

**User Story:** As a User, I want my identity to remain hidden from other Users during the bidding process, so that transactions are fair and unbiased.

#### Acceptance Criteria

1. WHILE a Product_Listing has an active bidding period, THE Backend SHALL represent the Seller using only an auto-generated anonymous alias in all API responses
2. WHILE a Product_Listing has an active bidding period, THE Backend SHALL represent each Buyer using only an auto-generated anonymous alias in all API responses
3. THE Frontend SHALL display only anonymous aliases for Sellers and Buyers on Product_Listing pages, Bid histories, and Message_Threads
4. WHEN a Bid is frozen (the Seller accepts the winning Bid after the Bidding_Deadline), THE Backend SHALL reveal the real display alias and BITS email address of both the Seller and the winning Buyer to each other
5. THE Backend SHALL generate unique anonymous aliases per Product_Listing so that a User's activity across different listings cannot be correlated
6. IF a User attempts to access another User's personal details via the API before a Bid is frozen, THEN THE Backend SHALL return only the anonymous alias

### Requirement 7: Private Messaging

**User Story:** As a Buyer, I want to send private messages to a Seller about a product, so that I can ask questions before placing a bid.

#### Acceptance Criteria

1. WHEN a Buyer clicks "Message Seller" on a Product_Listing detail page, THE Frontend SHALL open a Message_Thread between the Buyer and the Seller for that specific Product_Listing
2. WHILE the Bid on a Product_Listing is not frozen, THE Backend SHALL deliver messages using anonymous aliases only, without revealing personal details
3. WHEN a User sends a message in a Message_Thread, THE Backend SHALL store the message and deliver it to the recipient within 2 seconds
4. THE Frontend SHALL display Message_Threads in a chat-style interface with message timestamps and sender aliases
5. WHEN a new message is received, THE Frontend SHALL display a notification badge on the messaging icon
6. THE Backend SHALL retain all Message_Thread history for the duration of the Product_Listing's lifecycle plus 30 days after the Bidding_Deadline
7. IF a User attempts to send a message containing the User's own personal details (email address or full name), THEN THE Backend SHALL warn the User that sharing personal information compromises Double_Blind anonymity

### Requirement 8: Bid Freezing and Transaction Completion

**User Story:** As a Seller, I want to accept the winning bid after the deadline, so that the transaction can be completed and identities revealed.

#### Acceptance Criteria

1. WHEN the Bidding_Deadline passes and a winning Bid exists, THE Backend SHALL notify the Seller with the winning Bid amount and prompt the Seller to accept or reject the Bid
2. WHEN the Seller accepts the winning Bid, THE Backend SHALL transfer the held BITScoin from the Buyer's Wallet to the Seller's Wallet
3. WHEN the Seller accepts the winning Bid, THE Backend SHALL reveal the identities of both the Seller and the Buyer to each other as per the Double_Blind rules
4. IF the Seller rejects the winning Bid, THEN THE Backend SHALL release the held BITScoin back to the Buyer's Wallet and mark the Product_Listing as unsold
5. IF the Seller does not respond to the winning Bid notification within 72 hours, THEN THE Backend SHALL automatically release the held BITScoin back to the Buyer's Wallet and mark the Product_Listing as expired
6. WHEN a transaction is completed, THE Backend SHALL create a transaction record containing the Product_Listing identifier, the Buyer identifier, the Seller identifier, the final Bid amount, and the completion timestamp

### Requirement 9: Responsive UI and Mobile Support

**User Story:** As a User, I want to use BITSbids on both my desktop and mobile phone, so that I can buy and sell products from any device.

#### Acceptance Criteria

1. THE Frontend SHALL render all pages using a responsive layout that adapts to screen widths from 320 pixels to 2560 pixels
2. THE Frontend SHALL use a mobile-first CSS approach with breakpoints at 768 pixels (tablet) and 1024 pixels (desktop)
3. WHEN viewed on a screen narrower than 768 pixels, THE Frontend SHALL display a bottom navigation bar for primary navigation
4. WHEN viewed on a screen wider than or equal to 768 pixels, THE Frontend SHALL display a side or top navigation bar for primary navigation
5. THE Frontend SHALL support touch gestures for image gallery swiping on mobile devices
6. THE Frontend SHALL load the initial page content within 3 seconds on a 4G mobile connection

### Requirement 10: Notifications

**User Story:** As a User, I want to receive notifications about bid updates, messages, and listing events, so that I stay informed about my activity.

#### Acceptance Criteria

1. WHEN a Buyer is outbid on a Product_Listing, THE Backend SHALL send a notification to the outbid Buyer within 5 seconds
2. WHEN the Bidding_Deadline for a Product_Listing is reached, THE Backend SHALL send a notification to all Buyers who placed Bids on that listing
3. WHEN a new message is received in a Message_Thread, THE Backend SHALL send a notification to the recipient User
4. WHEN a Seller's Product_Listing receives its first Bid, THE Backend SHALL send a notification to the Seller
5. THE Frontend SHALL display notifications in a notification panel accessible from the navigation bar
6. THE Frontend SHALL display an unread notification count badge on the notification icon

### Requirement 11: Project Setup and Deployment

**User Story:** As a developer, I want a well-structured project with clear setup instructions, so that I can build, test, and deploy the Platform from scratch.

#### Acceptance Criteria

1. THE Frontend SHALL be initialized as a React + Vite project with JavaScript (no TypeScript)
2. THE Backend SHALL be initialized as a Spring Boot project using Gradle or Maven with Java 17 or later
3. THE Backend SHALL expose a RESTful API with OpenAPI/Swagger documentation
4. THE Platform SHALL include a Docker Compose configuration for local development that starts the Frontend, Backend, and a PostgreSQL database
5. THE Platform SHALL include environment-specific configuration files for development, staging, and production environments
6. THE Backend SHALL include database migration scripts using Flyway or Liquibase for schema versioning
7. THE Frontend SHALL use a component library or design system (e.g., Material UI, Ant Design, or Tailwind CSS) for consistent styling
