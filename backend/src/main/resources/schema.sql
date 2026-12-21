CREATE TABLE IF NOT EXISTS destinations (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    active BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS attractions (
    id VARCHAR(64) PRIMARY KEY,
    destination_id VARCHAR(64) NOT NULL REFERENCES destinations(id),
    name VARCHAR(200) NOT NULL,
    interest VARCHAR(200) NOT NULL,
    visit_minutes INTEGER NOT NULL CHECK (visit_minutes > 0),
    estimated_cost_vnd INTEGER NOT NULL CHECK (estimated_cost_vnd >= 0),
    active BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS saved_itineraries (
    id VARCHAR(64) PRIMARY KEY,
    title VARCHAR(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS saved_visits (
    itinerary_id VARCHAR(64) NOT NULL REFERENCES saved_itineraries(id),
    visit_position INTEGER NOT NULL,
    attraction_id VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    interest VARCHAR(200) NOT NULL,
    visit_minutes INTEGER NOT NULL,
    estimated_cost_vnd INTEGER NOT NULL,
    PRIMARY KEY (itinerary_id, visit_position)
);
