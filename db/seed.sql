-- EventMasterDZ demo data. Run after schema.sql:
--   mysql -u root < db/seed.sql
-- WARNING: empties every EventMasterDZ table first.
--
-- Demo accounts (all share the test password  Demo@1234 ):
--   admin@eventmaster.dz        ADMIN
--   organizer1@eventmaster.dz   ORGANIZER
--   organizer2@eventmaster.dz   ORGANIZER
--   amine@example.com, sara@example.com, yacine@example.com, lina@example.com   PARTICIPANT

USE eventmasterdz;
SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE notifications;
TRUNCATE TABLE payments;
TRUNCATE TABLE tickets;
TRUNCATE TABLE reservations;
TRUNCATE TABLE events;
TRUNCATE TABLE venues;
TRUNCATE TABLE categories;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

SET @pwd = 'Demo@1234';

INSERT INTO users (id, full_name, email, password, phone, role) VALUES
(1, 'Administrateur Principal', 'admin@eventmaster.dz',      @pwd, '0550000001', 'ADMIN'),
(2, 'Karim Benali',             'organizer1@eventmaster.dz', @pwd, '0550000002', 'ORGANIZER'),
(3, 'Nadia Haddad',             'organizer2@eventmaster.dz', @pwd, '0550000003', 'ORGANIZER'),
(4, 'Amine Cherif',             'amine@example.com',         @pwd, '0660000004', 'PARTICIPANT'),
(5, 'Sara Mansouri',            'sara@example.com',          @pwd, '0660000005', 'PARTICIPANT'),
(6, 'Yacine Boudiaf',           'yacine@example.com',        @pwd, '0770000006', 'PARTICIPANT'),
(7, 'Lina Ferhat',              'lina@example.com',          @pwd, '0770000007', 'PARTICIPANT');

INSERT INTO categories (id, name, description) VALUES
(1, 'Concert',    'Live music and shows'),
(2, 'Training',   'Workshops and professional training'),
(3, 'Conference', 'Talks, seminars and forums'),
(4, 'Sport',      'Tournaments and sporting events'),
(5, 'Exhibition', 'Fairs, art and craft exhibitions');

INSERT INTO venues (id, name, address, city, capacity) VALUES
(1, 'Grande Salle des Spectacles', '12 Boulevard de l''Indépendance', 'Alger',       800),
(2, 'Centre de Formation El Ilm',  '5 Rue des Frères Bouadou',        'Alger',       120),
(3, 'Complexe Sportif El Wiam',    'Route de l''Université',          'Oran',        3000),
(4, 'Palais des Expositions',      'Avenue de l''ALN',                'Constantine', 400);

INSERT INTO events (id, title, description, category_id, venue_id, organizer_id, start_at, end_at, max_participants, price, status) VALUES
(1, 'Soirée Chaâbi',                 'An evening of classic chaâbi music with a full orchestra.',      1, 1, 2, '2026-12-18 20:00:00', '2026-12-18 23:00:00', 500,  1500.00, 'PUBLISHED'),
(2, 'Formation Développement Android','One-day hands-on Kotlin and Android Studio training.',           2, 2, 3, '2026-12-12 09:00:00', '2026-12-12 17:00:00', 40,   3000.00, 'PUBLISHED'),
(3, 'Conférence Intelligence Artificielle','Talks on AI applications in Algerian companies.',           3, 2, 3, '2027-01-15 10:00:00', '2027-01-15 16:00:00', 100,  1000.00, 'PUBLISHED'),
(4, 'Tournoi de Futsal Inter-Clubs', 'Regional futsal tournament, group stage and finals.',             4, 3, 2, '2027-01-23 14:00:00', '2027-01-23 19:00:00', 1000, 300.00,  'PUBLISHED'),
(5, 'Exposition Artisanat Traditionnel','Pottery, carpets, jewellery and copperware. Free entry.',      5, 4, 2, '2027-02-05 10:00:00', '2027-02-05 18:00:00', 300,  0.00,    'PUBLISHED'),
(6, 'Concert Andalou',               'Andalusian music night.',                                         1, 1, 2, '2026-10-24 20:00:00', '2026-10-24 22:30:00', 400,  1200.00, 'COMPLETED'),
(7, 'Atelier Marketing Digital',     'Half-day workshop on social media marketing.',                    2, 2, 3, '2026-11-14 09:00:00', '2026-11-14 13:00:00', 50,   2000.00, 'COMPLETED');

-- total_amount = seats x event price
INSERT INTO reservations (id, user_id, event_id, seats, total_amount, status, created_at) VALUES
(1, 4, 6, 2, 2400.00, 'CONFIRMED', '2026-10-10 11:20:00'),
(2, 5, 6, 1, 1200.00, 'CONFIRMED', '2026-10-12 18:05:00'),
(3, 6, 7, 1, 2000.00, 'CONFIRMED', '2026-11-02 09:40:00'),
(4, 4, 1, 2, 3000.00, 'CONFIRMED', '2026-11-20 14:15:00'),
(5, 5, 1, 4, 6000.00, 'PENDING',   '2026-11-25 20:30:00'),
(6, 6, 2, 1, 3000.00, 'CONFIRMED', '2026-11-22 10:00:00'),
(7, 7, 3, 2, 2000.00, 'CANCELLED', '2026-11-18 16:45:00'),
(8, 7, 4, 3, 900.00,  'DECLINED',  '2026-11-26 12:10:00'),
(9, 5, 5, 2, 0.00,    'CONFIRMED', '2026-11-27 08:55:00');

INSERT INTO payments (reservation_id, amount, method, status, paid_at, created_at) VALUES
(1, 2400.00, 'CARD',      'PAID',     '2026-10-10 11:22:00', '2026-10-10 11:20:00'),
(2, 1200.00, 'CASH',      'PAID',     '2026-10-12 18:06:00', '2026-10-12 18:05:00'),
(3, 2000.00, 'CCP',       'PAID',     '2026-11-02 09:45:00', '2026-11-02 09:40:00'),
(4, 3000.00, 'BARIDIMOB', 'PAID',     '2026-11-20 14:17:00', '2026-11-20 14:15:00'),
(5, 6000.00, 'CARD',      'PENDING',  NULL,                  '2026-11-25 20:30:00'),
(6, 3000.00, 'CARD',      'PAID',     '2026-11-22 10:02:00', '2026-11-22 10:00:00'),
(7, 2000.00, 'CARD',      'REFUNDED', '2026-11-18 16:47:00', '2026-11-18 16:45:00'),
(9, 0.00,    'CASH',      'PAID',     '2026-11-27 08:55:00', '2026-11-27 08:55:00');

-- one ticket per seat of each confirmed reservation
INSERT INTO tickets (reservation_id, ticket_code, status, issued_at, used_at) VALUES
(1, 'EMDZ-000001-K7QX2M', 'USED',      '2026-10-10 11:22:00', '2026-10-24 19:41:00'),
(1, 'EMDZ-000001-P3ZT8W', 'USED',      '2026-10-10 11:22:00', '2026-10-24 19:41:00'),
(2, 'EMDZ-000002-H9LB4C', 'USED',      '2026-10-12 18:06:00', '2026-10-24 19:55:00'),
(3, 'EMDZ-000003-R5NV7D', 'USED',      '2026-11-02 09:45:00', '2026-11-14 08:50:00'),
(4, 'EMDZ-000004-T2GY6J', 'VALID',     '2026-11-20 14:17:00', NULL),
(4, 'EMDZ-000004-W8FA3S', 'VALID',     '2026-11-20 14:17:00', NULL),
(6, 'EMDZ-000006-M4XC9E', 'VALID',     '2026-11-22 10:02:00', NULL),
(7, 'EMDZ-000007-B6UK1N', 'CANCELLED', '2026-11-18 16:47:00', NULL),
(7, 'EMDZ-000007-D1HP5R', 'CANCELLED', '2026-11-18 16:47:00', NULL),
(9, 'EMDZ-000009-V7JE2Q', 'VALID',     '2026-11-27 08:55:00', NULL),
(9, 'EMDZ-000009-Z3SM8L', 'VALID',     '2026-11-27 08:55:00', NULL);

INSERT INTO notifications (user_id, title, message, is_read, created_at) VALUES
(4, 'Reservation confirmed', 'Your 2 seats for "Soirée Chaâbi" are confirmed. Your tickets are ready.', FALSE, '2026-11-20 14:17:00'),
(5, 'Reservation received',  'Your request for 4 seats for "Soirée Chaâbi" is awaiting confirmation.',   FALSE, '2026-11-25 20:30:00'),
(7, 'Reservation declined',  'Your reservation for "Tournoi de Futsal Inter-Clubs" was declined.',        TRUE,  '2026-11-26 15:00:00'),
(2, 'New reservation',       'Sara Mansouri requested 4 seats for "Soirée Chaâbi".',                      FALSE, '2026-11-25 20:30:00');
