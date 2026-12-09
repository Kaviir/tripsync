-- Deleting a trip must also remove everything that belongs to it
-- (before this migration deleting a trip with expenses/documents/etc. failed with an FK error).

ALTER TABLE trip_members DROP FOREIGN KEY fk_trip_members_trip;
ALTER TABLE trip_members ADD CONSTRAINT fk_trip_members_trip
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE;

ALTER TABLE invitations DROP FOREIGN KEY fk_trip_invitations_trip;
ALTER TABLE invitations ADD CONSTRAINT fk_trip_invitations_trip
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE;

ALTER TABLE itineraries DROP FOREIGN KEY fk_itineraries_trip;
ALTER TABLE itineraries ADD CONSTRAINT fk_itineraries_trip
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE;

ALTER TABLE activities DROP FOREIGN KEY fk_activities_itinerary;
ALTER TABLE activities ADD CONSTRAINT fk_activities_itinerary
    FOREIGN KEY (itinerary_id) REFERENCES itineraries(id) ON DELETE CASCADE;

ALTER TABLE documents DROP FOREIGN KEY fk_documents_trip;
ALTER TABLE documents ADD CONSTRAINT fk_documents_trip
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE;

ALTER TABLE notifications DROP FOREIGN KEY fk_notifications_trip;
ALTER TABLE notifications ADD CONSTRAINT fk_notifications_trip
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE;

ALTER TABLE expenses DROP FOREIGN KEY fk_expenses_trip;
ALTER TABLE expenses ADD CONSTRAINT fk_expenses_trip
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE;

ALTER TABLE expense_splits DROP FOREIGN KEY fk_expense_splits_expense;
ALTER TABLE expense_splits ADD CONSTRAINT fk_expense_splits_expense
    FOREIGN KEY (expense_id) REFERENCES expenses(id) ON DELETE CASCADE;

ALTER TABLE settlements DROP FOREIGN KEY fk_settlements_trip;
ALTER TABLE settlements ADD CONSTRAINT fk_settlements_trip
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE;
