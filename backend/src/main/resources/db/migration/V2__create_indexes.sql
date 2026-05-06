-- V2: Indexes and triggers for BITSbids platform

-- GIN index on search_vector for full-text search
CREATE INDEX idx_product_listings_search_vector ON product_listings USING GIN (search_vector);

-- B-tree composite: category browsing + active listings
CREATE INDEX idx_product_listings_category_status_deadline ON product_listings (category, status, bidding_deadline);

-- B-tree composite: seller's listings lookup
CREATE INDEX idx_product_listings_seller_status ON product_listings (seller_id, status);

-- B-tree composite: highest bid lookup
CREATE INDEX idx_bids_listing_amount_desc ON bids (listing_id, amount DESC);

-- B-tree composite: buyer's active bids
CREATE INDEX idx_bids_buyer_status ON bids (buyer_id, status);

-- B-tree composite: active holds lookup
CREATE INDEX idx_wallet_holds_wallet_status ON wallet_holds (wallet_id, status);

-- B-tree composite: message thread ordering
CREATE INDEX idx_messages_listing_created ON messages (listing_id, created_at);

-- B-tree composite: unread notifications
CREATE INDEX idx_notifications_user_read_created ON notifications (user_id, is_read, created_at DESC);

-- Trigger function to auto-update search_vector from title, description, and category
CREATE OR REPLACE FUNCTION update_product_listing_search_vector()
RETURNS TRIGGER AS $$
BEGIN
    NEW.search_vector :=
        setweight(to_tsvector('english', COALESCE(NEW.title, '')), 'A') ||
        setweight(to_tsvector('english', COALESCE(NEW.description, '')), 'B') ||
        setweight(to_tsvector('english', COALESCE(NEW.category, '')), 'C');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger on insert/update of product_listings
CREATE TRIGGER trg_product_listings_search_vector
    BEFORE INSERT OR UPDATE OF title, description, category
    ON product_listings
    FOR EACH ROW
    EXECUTE FUNCTION update_product_listing_search_vector();
