insert into rooms (name, location, capacity, resources)
values
    ('Atlas', 'Floor 1', 4, 'TV, Whiteboard'),
    ('Orion', 'Floor 2', 8, 'Projector, Video'),
    ('Zenith', 'Floor 3', 16, 'Conference Screen')
on conflict (name) do nothing;
