-- PostgreSQL does not index foreign key columns automatically.
-- These columns are used in joins (journalist profile and search), bulk deletes and "theme in use" checks.
CREATE INDEX ix_activity_journalist_id ON activity (journalist_id);
CREATE INDEX ix_activity_media_id ON activity (media_id);
CREATE INDEX ix_activity_themes_theme_id ON activity_themes (theme_id);
CREATE INDEX ix_interaction_log_journalist_id ON interaction_log (journalist_id);
CREATE INDEX ix_interaction_log_activity_id ON interaction_log (activity_id);
CREATE INDEX ix_user_role_role_id ON user_role (role_id);
