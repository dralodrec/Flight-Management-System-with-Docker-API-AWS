#!/usr/bin/env python3
"""Populate the local Flight Management REST API with fictional demo data.
No deletes or updates. Uses actual IDs returned by the API. Python 3 standard library only.
"""
import argparse
import getpass
from urllib.parse import urlsplit
import json
from datetime import date, datetime, time, timedelta, timezone
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError

BASE = 'http://localhost:8080/api'
TOKEN = None
AIRPORTS = [
    ('YYT', "St. John's International Airport", "St. John's", 'Canada', 'America/St_Johns'),
    ('YYZ', 'Toronto Pearson International Airport', 'Toronto', 'Canada', 'America/Toronto'),
    ('YHZ', 'Halifax Stanfield International Airport', 'Halifax', 'Canada', 'America/Halifax'),
    ('YUL', 'Montreal-Trudeau International Airport', 'Montreal', 'Canada', 'America/Toronto'),
    ('YOW', 'Ottawa International Airport', 'Ottawa', 'Canada', 'America/Toronto'),
]
AIRLINES = [('AC', 'Air Canada'), ('WS', 'WestJet'), ('PD', 'Porter Airlines'), ('TS', 'Air Transat')]
TYPES = [('Airbus','A320',150), ('Boeing','737-800',174), ('Embraer','E195-E2',132), ('Airbus','A321',199)]
STATUSES = ['SCHEDULED', 'BOARDING', 'DELAYED', 'DEPARTED', 'ARRIVED', 'CANCELLED']


def request(method, path, data=None):
    req = Request(BASE + '/' + path, data=None if data is None else json.dumps(data).encode(),
                  headers={'Content-Type':'application/json', 'Accept':'application/json', **({'Authorization':'Bearer '+TOKEN} if TOKEN else {})}, method=method)
    try:
        with urlopen(req, timeout=15) as response:
            expected = 200 if method == 'GET' else 201
            body = response.read().decode()
            if response.status != expected:
                raise RuntimeError(f'{method} {path}: expected {expected}, got {response.status}: {body}')
            return json.loads(body)
    except HTTPError as error:
        raise RuntimeError(f'{method} {path}: HTTP {error.code}: {error.read().decode(errors="replace")}') from error
    except URLError as error:
        raise RuntimeError(f'Cannot reach local API: {error.reason}. Start Spring Boot first.') from error


def seed(day):
    paths = ['airports','airlines','aircraft','gates','flights']
    existing = {p: request('GET', p) for p in paths}
    if not all(isinstance(v,list) for v in existing.values()):
        raise RuntimeError('Expected JSON arrays from collection endpoints.')
    counts = {p: [0,0] for p in paths}

    def ensure(path, body, keys, relationships=()):
        matches = [x for x in existing[path] if all(x.get(k) == body[k] for k in keys)]
        if len(matches) > 1:
            raise RuntimeError(f'Ambiguous existing {path} record: { {k:body[k] for k in keys} }')
        if matches:
            item = matches[0]
            if any(item.get(k) != body[k] for k in relationships):
                raise RuntimeError(f'Existing {path} ID {item.get("id")} has different relationships; no data overwritten.')
            counts[path][1] += 1
        else:
            item = request('POST', path, body)
            existing[path].append(item)
            counts[path][0] += 1
        if not isinstance(item.get('id'), int) or item['id'] <= 0:
            raise RuntimeError(f'{path}: missing generated ID in response: {item}')
        return item['id']

    airports = {code: ensure('airports', dict(name=name, iataCode=code, city=city, country=country, timezone=zone), ['iataCode'])
                for code,name,city,country,zone in AIRPORTS}
    airlines = {code: ensure('airlines', dict(name=name, iataCode=code, country='Canada'), ['iataCode'])
                for code,name in AIRLINES}
    aircraft = []
    for i in range(10):
        airline = AIRLINES[i % len(AIRLINES)][0]
        manufacturer, model, capacity = TYPES[i % len(TYPES)]
        aircraft.append((ensure('aircraft', dict(registrationNumber=f'DEMO-{i+1:03}', manufacturer=manufacturer,
                         model=model, capacity=capacity, airlineId=airlines[airline]), ['registrationNumber'], ['airlineId']), airline))
    gates = {}
    for code in airports:
        for g in range(1,5):
            gates[code,g] = ensure('gates', dict(gateNumber=f'D{g}', terminal='Demo', airportId=airports[code]),
                                    ['airportId','terminal','gateNumber'])
    codes = list(airports)
    start = datetime.combine(day, time(6), timezone.utc)
    for i,(aircraft_id,airline) in enumerate(aircraft):
        for leg in range(3):
            origin, destination = codes[(i+leg)%5], codes[(i+leg+1)%5]
            departure = start + timedelta(minutes=15*i, hours=4*leg)
            arrival = departure + timedelta(hours=2, minutes=15)
            stamp = lambda dt: dt.isoformat(timespec='seconds').replace('+00:00','Z')
            body = dict(flightNumber=f'{airline}-DEMO-{i*3+leg+1:03}', airlineId=airlines[airline], aircraftId=aircraft_id,
                        originAirportId=airports[origin], destinationAirportId=airports[destination],
                        departureGateId=gates[origin, i%4+1], arrivalGateId=gates[destination,i%4+1],
                        scheduledDeparture=stamp(departure), scheduledArrival=stamp(arrival), status=STATUSES[(i+leg)%6])
            ensure('flights', body, ['flightNumber','scheduledDeparture'],
                   ['airlineId','aircraftId','originAirportId','destinationAirportId','departureGateId','arrivalGateId'])
    print(f'\nDemo schedule date: {day} (UTC). Fictional schedules, not live flight information.')
    print(f'{"Module":<12}{"Created":>9}{"Reused":>9}')
    for p, (created,reused) in counts.items():
        print(f'{p:<12}{created:>9}{reused:>9}')
    print('\nAirport IDs:', ', '.join(f'{code}={id_}' for code,id_ in airports.items()))
    print('YYT arrivals:', BASE + f'/flights/arrivals?airportId={airports["YYT"]}')
    print('YYT departures:', BASE + f'/flights/departures?airportId={airports["YYT"]}')
    print('Finished. Existing records were not overwritten or deleted.')

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--base-url', default=BASE, help='API base URL, including /api (default: http://localhost:8080/api). Use http://localhost:8081/api for Docker.')
    parser.add_argument('--username', default='admin', help='Administrator username')
    parser.add_argument('--date', type=date.fromisoformat, default=datetime.now(timezone.utc).date(), help='UTC schedule date (YYYY-MM-DD; default today). Use the same date to rerun without adding another day of flights.')
    args = parser.parse_args()
    BASE = args.base_url.rstrip('/')
    try:
        target = urlsplit(BASE)
        if target.scheme != 'https' and not (target.scheme == 'http' and target.hostname in ('localhost','127.0.0.1','::1')):
            raise ValueError('Use HTTPS or a loopback development URL for login.')
        # Do not follow redirects when credentials or tokens are sent.
        class NoRedirect(__import__('urllib.request', fromlist=['HTTPRedirectHandler']).HTTPRedirectHandler):
            def redirect_request(self, req, fp, code, msg, headers, newurl):
                return None
        from urllib.request import build_opener, install_opener
        install_opener(build_opener(NoRedirect()))
        password = getpass.getpass('Administrator password: ')
        req = Request(BASE + '/auth/login', data=json.dumps({'username':args.username,'password':password}).encode(), headers={'Content-Type':'application/json'}, method='POST')
        try:
            with urlopen(req, timeout=15) as response:
                TOKEN = json.load(response)['accessToken']
        except HTTPError as error:
            raise RuntimeError(f'Login failed: HTTP {error.code}') from None
        del password, req
        seed(args.date)
    except (RuntimeError, ValueError, KeyError) as exc:
        raise SystemExit(f'ERROR: {exc}\nPartial inserts may remain; rerun with the same date after fixing the error.')
