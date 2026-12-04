-- Product module — Product Truth (Admin authority). Only the product module reads or writes this schema.
CREATE SCHEMA IF NOT EXISTS product;

CREATE TABLE product.product_family (
    code        VARCHAR(12)  PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    description TEXT,
    active      BOOLEAN      NOT NULL DEFAULT TRUE
);
CREATE TABLE product.product_category (LIKE product.product_family INCLUDING ALL);
CREATE TABLE product.product_profile  (LIKE product.product_family INCLUDING ALL);
CREATE TABLE product.product_variant  (LIKE product.product_family INCLUDING ALL);

-- skuId = [PRODUCTFAMILY]-[CATEGORY]-[PROFILE]-[VARIANT] (BR-88). No SKU Code, no skuVersion (BR-85, BR-89).
-- Rows are never deleted: SKU deletion retires the record so a skuId is never reused (BR-22).
CREATE TABLE product.sku (
    sku_id                   VARCHAR(60)   PRIMARY KEY,
    family_code              VARCHAR(12)   NOT NULL REFERENCES product.product_family (code),
    category_code            VARCHAR(12)   NOT NULL REFERENCES product.product_category (code),
    profile_code             VARCHAR(12)   NOT NULL REFERENCES product.product_profile (code),
    variant_code             VARCHAR(12)   NOT NULL REFERENCES product.product_variant (code),
    name                     VARCHAR(200)  NOT NULL,
    description              TEXT,
    status                   VARCHAR(12)   NOT NULL CHECK (status IN ('ACTIVE', 'INACTIVE', 'RETIRED')),
    width_mm                 NUMERIC(12, 3),
    height_mm                NUMERIC(12, 3),
    thickness_mm             NUMERIC(12, 3),
    coverage_sqm             NUMERIC(12, 4),
    unit_of_measure          VARCHAR(12)   NOT NULL,
    finish_code              VARCHAR(40),
    colour_name              VARCHAR(80),
    colour_hex               VARCHAR(7),
    material                 VARCHAR(120),
    installation_product     BOOLEAN       NOT NULL DEFAULT FALSE,
    technical_specifications JSONB         NOT NULL DEFAULT '{}'::jsonb,
    image_key                VARCHAR(300),
    created_at               TIMESTAMPTZ   NOT NULL,
    updated_at               TIMESTAMPTZ   NOT NULL,
    CONSTRAINT sku_identity_pattern CHECK (sku_id = family_code || '-' || category_code || '-' || profile_code || '-' || variant_code),
    CONSTRAINT sku_identity_unique UNIQUE (family_code, category_code, profile_code, variant_code)
);

-- Permitted BOM classification owned by Product Truth (§6.4.1). Installation Products are not a class (BR-97).
CREATE TABLE product.sku_permitted_classification (
    sku_id         VARCHAR(60) NOT NULL REFERENCES product.sku (sku_id),
    classification VARCHAR(10) NOT NULL CHECK (classification IN ('PRIMARY', 'OPTION', 'ADD_ON')),
    PRIMARY KEY (sku_id, classification)
);

-- Defence in depth for BR-87a / BR-87b: identity-generating attributes and skuId can never change.
CREATE FUNCTION product.prevent_sku_identity_change() RETURNS trigger AS $$
BEGIN
    IF NEW.sku_id <> OLD.sku_id OR NEW.family_code <> OLD.family_code OR NEW.category_code <> OLD.category_code
       OR NEW.profile_code <> OLD.profile_code OR NEW.variant_code <> OLD.variant_code THEN
        RAISE EXCEPTION 'skuId and identity-generating attributes are immutable (BR-87a, BR-87b)';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER sku_identity_immutable BEFORE UPDATE ON product.sku
    FOR EACH ROW EXECUTE FUNCTION product.prevent_sku_identity_change();

CREATE FUNCTION product.prevent_sku_delete() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'SKU rows are never deleted; retire the SKU instead so the skuId is never reused (BR-22)';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER sku_never_deleted BEFORE DELETE ON product.sku
    FOR EACH ROW EXECUTE FUNCTION product.prevent_sku_delete();
