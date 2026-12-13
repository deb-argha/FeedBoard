ALTER TABLE boards
    ALTER COLUMN title TYPE VARCHAR(120);

ALTER TABLE boards
    ADD COLUMN description VARCHAR(500);

ALTER TABLE posts
    ADD COLUMN category VARCHAR(16);

UPDATE posts
SET category = 'IDEA'
WHERE category IS NULL;

ALTER TABLE posts
    ALTER COLUMN category SET NOT NULL;

ALTER TABLE posts
    ADD CONSTRAINT ck_posts_category
    CHECK (category IN ('IDEA', 'QUESTION', 'COMPLAINT'));

ALTER TABLE posts
    ADD CONSTRAINT ck_posts_content_length
    CHECK (char_length(content) <= 1000);

ALTER TABLE posts
    ADD COLUMN author_name VARCHAR(40);
