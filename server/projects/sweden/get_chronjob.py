import json
import logging
import requests
import time
from datetime import datetime
from . import db
from dotenv import dotenv_values
import re
import xml.etree.ElementTree as ET

PROJECT_ROOT = '../'

def parse_date(date_str):
    """Validate and return date string in YYYY-MM-DD format, or None if invalid."""
    if not date_str:
        return None
    try:
        datetime.strptime(date_str, '%Y-%m-%d')
        return date_str
    except (ValueError, TypeError):
        return None

def extract_num_yrkanden(dok):
    """Extract the number of yrkanden from a dokumentlista document's sokdata.statusrad field."""
    try:
        sokdata = dok.get('sokdata')
        if not sokdata:
            return None
        status_text = sokdata.get('statusrad', '') or ''
        if not status_text:
            return None
        # Format 1: "(5 yrkanden)" - used by newer motions
        match = re.search(r'\((\d+) yrkanden?\)', status_text)
        if match:
            return int(match.group(1))
        # Format 2: "<dt>Förslag</dt> <dd>5</dd>" - used by older motions
        match = re.search(r'<dt>Förslag</dt>\s*<dd>(\d+)</dd>', status_text)
        if match:
            return int(match.group(1))
    except (AttributeError, TypeError):
        pass
    return None

# Required headers on Ubuntu to prevent disconnects
requests.utils.default_headers()
{
    'User-Agent': 'python-requests/2.31.0',
    'Accept-Encoding': 'gzip, deflate',
    'Accept': '*/*',
    'Connection': 'keep-alive',
}

def fetch_detailed_vote_info(xml_link):
    r = requests.get(xml_link, verify=True)
    root = ET.fromstring(r.content)
    votes = []
    for votering in root.findall(".//votering"):
        #Important data
        name = votering.findtext("namn")
        vote = votering.findtext("rost")
        avser = votering.findtext("avser")
        parti = votering.findtext("parti")
        intressent_id = votering.findtext("intressent_id") #maybe can be used for profile-pic?
        punkt = votering.findtext("punkt") #Corresponds to forslag_number
        banknummer = votering.findtext("banknummer") # goes from 1-349. Can be used to find seat in vote-diagram

        #Fun data
        kon = votering.findtext("kon")
        fodd = votering.findtext("fodd") #Year
        valkrets = votering.findtext("valkrets")

        if name == None and vote == None and avser == None and parti == None and intressent_id == None and punkt == None and banknummer == None and kon == None and fodd == None and valkrets == None:
            continue
        elif avser == "sakfrågan":
            #I think this is always true
            votes.append({"name": name, "vote": vote, "punkt": int(punkt)-1, "banknummer": banknummer,  "parti": parti, "intressentId":
                                    intressent_id, "kon": kon, "fodd": fodd, "valkrets": valkrets})
        elif xml_link not in printed_betanks:
            logging.warning("Unexpected avser value in vote XML, link=%s avser=%s", xml_link, avser)
            printed_betanks.append(xml_link)
    return votes

def parse_dok_in_forslag(forslag_text, forslag_passed):
    """
    Parse forslag text to extract motioner/propositioner and whether they were passed.

    The forslag_passed parameter indicates whether riksdagen voted to pass this forslag.
    If forslag_passed is True:
        - Documents with "bifaller" are passed (True)
        - Documents with "avslår" are rejected (False)
    If forslag_passed is False:
        - The committee's recommendation was not followed, outcome is uncertain (None)
    If forslag_passed is None:
        - Not yet voted on, outcome unknown (None)

    Returns a list of dicts with:
        - dok_human_id: e.g. "2025/26:2792"
        - dok_type: "motion" or "proposition"
        - yrkande: e.g. "1", "1 och 6", "1-3", or None
        - passed: True, False, or None
    """
    if not forslag_text:
        return []

    results = []

    # Pattern to find document IDs (handles both with and without HTML anchor tags)
    doc_id_pattern = r'\b(\d{4}/\d{2}:\d+)\b'

    text = forslag_text

    # Find all occurrences of bifaller/avslår and their positions
    bifaller_pattern = r'\bbifaller\b'
    avslar_pattern = r'\bavsl\u00e5r\b'

    bifaller_matches = [(m.start(), 'bifaller') for m in re.finditer(bifaller_pattern, text, re.IGNORECASE)]
    avslar_matches = [(m.start(), 'avslar') for m in re.finditer(avslar_pattern, text, re.IGNORECASE)]

    all_matches = sorted(bifaller_matches + avslar_matches, key=lambda x: x[0])

    if not all_matches:
        # No bifaller/avslår found, return documents with passed=None
        for match in re.finditer(doc_id_pattern, text):
            doc_id = match.group(1)
            dok_type = _determine_dok_type(text, match.start())
            yrkande = _extract_yrkande(text, match.end())
            results.append({
                'dok_human_id': doc_id,
                'dok_type': dok_type,
                'yrkande': yrkande,
                'passed': None
            })
        return results

    # Process each bifaller/avslår segment
    for i, (pos, recommendation) in enumerate(all_matches):
        # Find end of this segment (start of next segment or end of text)
        if i + 1 < len(all_matches):
            end_pos = all_matches[i + 1][0]
        else:
            end_pos = len(text)

        segment = text[pos:end_pos]
        # Determine doc type from context (proposition/motion keywords)
        segment_dok_type = _determine_segment_dok_type(segment)

        # Determine passed status based on forslag vote and recommendation
        if forslag_passed is None:
            # Not yet voted on
            doc_passed = None
        elif forslag_passed:
            # Forslag was passed, so committee recommendation is followed
            doc_passed = (recommendation == 'bifaller')
        else:
            # Forslag was rejected - outcome uncertain
            doc_passed = None
        # Find all document IDs in this segment
        for match in re.finditer(doc_id_pattern, segment):
            doc_id = match.group(1)
            # Try to determine specific type for this document
            dok_type = _determine_dok_type(segment, match.start()) or segment_dok_type
            yrkande = _extract_yrkande(segment, match.end())
            results.append({
                'dok_human_id': doc_id,
                'dok_type': dok_type,
                'yrkande': yrkande,
                'passed': doc_passed
            })

    return results


def _determine_segment_dok_type(segment):
    """Determine the dominant document type for a segment based on keywords."""
    segment_lower = segment.lower()

    # Check for proposition keywords first (more specific)
    prop_keywords = ['proposition', 'propositioner', 'propositionerna']
    motion_keywords = ['motion', 'motioner', 'motionerna']

    prop_count = sum(1 for kw in prop_keywords if kw in segment_lower)
    motion_count = sum(1 for kw in motion_keywords if kw in segment_lower)

    if prop_count > motion_count:
        return 'proposition'
    elif motion_count > 0:
        return 'motion'
    return 'unknown'


def _determine_dok_type(text, doc_pos):
    """
    Determine if a document is a motion or proposition based on surrounding context.
    Look backwards from the document position for type keywords.
    """
    start = 0
    context = text[start:doc_pos].lower()

    # Find the last occurrence of type keywords
    prop_keywords = ['proposition', 'propositioner', 'propositionerna']
    motion_keywords = ['motion', 'motioner', 'motionerna']

    last_prop_pos = -1
    last_motion_pos = -1

    for kw in prop_keywords:
        pos = context.rfind(kw)
        if pos > last_prop_pos:
            last_prop_pos = pos

    for kw in motion_keywords:
        pos = context.rfind(kw)
        if pos > last_motion_pos:
            last_motion_pos = pos

    if last_prop_pos > last_motion_pos:
        return 'proposition'
    elif last_motion_pos > -1:
        return 'motion'
    return 'unknown'


def _extract_yrkande(text, doc_end_pos):
    """
    Extract yrkande information following a document ID.
    Returns string like "1", "1 och 6", "1-3", or None.
    """
    # Look at text after the document ID (up to 200 chars or next document/section)
    remaining = text[doc_end_pos:doc_end_pos + 200]

    # Pattern to match yrkande specifications
    # Handles: "yrkande 1", "yrkandena 1 och 6", "yrkande 1-3", "yrkandena 1, 2 och 3"
    yrkande_pattern = r'\byrkande(?:n|na)?\s+([\d\s,och\-–]+?)(?=\s*[,.<]|\s+av\s|\s+i\s|\s+och\s+avsl|\s+samt|\s*$)'

    match = re.search(yrkande_pattern, remaining, re.IGNORECASE)
    if match:
        yrkande = match.group(1).strip()
        # Clean up the yrkande string
        yrkande = re.sub(r'\s+', ' ', yrkande)  # Normalize whitespace
        yrkande = yrkande.rstrip(',').strip()
        if yrkande:
            return yrkande

    return None


def get_ledamoter():
    r = requests.get("https://data.riksdagen.se/personlista/?utformat=json", verify=True)
    data = r.json()
    ledamoter = []
    for p in data["personlista"]["person"]:
        ledamoter.append({
            "name": f"{p.get('tilltalsnamn','')} {p.get('efternamn','')}".strip(),
            "intressentId": p.get("intressent_id"),
            "parti": p.get("parti"),
            "kon": p.get("kon"),
            "fodd": int(p["fodd_ar"]) if p.get("fodd_ar") else None,
            "valkrets": p.get("valkrets"),
            "profilePicUrl": p.get("bild_url_max") or p.get("bild_url_192") or p.get("bild_url_80")
        })
    return ledamoter


def get_betank_details(dokument, upcoming=False):
    #Gets the id, title, motions, propositions and votering from betank
    id = dokument['id']
    human_id = dokument["rm"] + ":" + dokument["beteckning"] + dokument["nummer"]
    date = dokument['datum'].split(' ')[0] #Ignore hours,minutes,seconds
    besluts_dag = dokument['beslutsdag']

    title = dokument['titel']
    bet_url = f'https://data.riksdagen.se/dokument/{id}.json'

    for _ in range(0,5):
        try:
            bet_response = requests.get(bet_url, verify=True)
        except Exception:
            time.sleep(1)
            continue

        bet_data = bet_response.json()['dokumentstatus']
        motioner_ids = []
        motioner_human_ids = []
        motioner_titles = []
        propositioner_ids = []
        propositioner_human_ids = []
        propositioner_titles = []
        try:
            referenser = bet_data['dokreferens']['referens']
            for referens in referenser:
                if referens['ref_dok_typ'] == 'mot':
                    motioner_ids.append(referens['ref_dok_id'])
                    motioner_human_ids.append(referens["ref_dok_rm"] + ":" + referens["ref_dok_bet"])
                    motioner_titles.append(referens['ref_dok_titel'])
                if referens['ref_dok_typ'] == 'prop':
                    propositioner_ids.append(referens['ref_dok_id'])
                    propositioner_titles.append(referens['ref_dok_titel'])
                    propositioner_human_ids.append(referens["ref_dok_rm"] + ":" + referens["ref_dok_bet"])


        except:
            #Weird betänkande
            continue
            # return None
        forslag = []
        detailed_vote_infos = []
        all_dok_forslag = []  # Collect all dok_forslag entries
        raw_forslag = None
        try:
            raw_forslag = bet_data['dokutskottsforslag']['utskottsforslag']
        except:
            #Weird betänkande
            return None
        if isinstance(raw_forslag, dict):
            #Make sure that raw_forslag is array (if there's only one forslag it wont be)
            raw_forslag = [raw_forslag]
        forslag_counter = 0
        for f in raw_forslag:
            forslag_title = f['forslag']
            votering_sammanfattning = f['votering_sammanfattning_html']
            pattern = r'\b\d{4}/\d{2}:\d+\b'

            def replacer(m):
                #Replaces motion_ids from förslag texts to an embedded link to the riksdagen document
                full = m.group(0)  # e.g., "2024/25:3379"
                doc_number = full.split(':')[1]  # "3379"
                id = ""

                for prop_id in propositioner_ids:
                    if prop_id[4:] == doc_number:
                        id=prop_id
                for motion_id in motioner_ids:
                    if motion_id[4:] == doc_number:
                        if id == "":
                            id=motion_id
                        else:
                            logging.warning("Prop and motion have the same doc_number: %s", doc_number)
                            start_index = m.start()
                            preceding_text = forslag_title[max(0, start_index - 30):start_index].lower()
                            if "Proposition" not in preceding_text:
                                id = motion_id
                if id == "":
                    logging.warning("No motion/proposition found matching doc_number %s", doc_number)
                    return id

                return f'<a href="https://data.riksdagen.se/dokument/{id}.pdf" style="color: blue;" target="_blank">{full}</a>'


            manglad_forslag_text = re.sub(pattern, replacer, forslag_title)
            if votering_sammanfattning == '':
                forslag.append([manglad_forslag_text, '1', '0', '0', '0'])
            else:
                votering_xml_link = f["votering_url_xml"]
                detailed_vote_info = fetch_detailed_vote_info(votering_xml_link)
                detailed_vote_infos.append(detailed_vote_info)
                if isinstance(votering_sammanfattning['table'], dict):
                    try:
                        resultat = [manglad_forslag_text] + votering_sammanfattning['table']['tfooter']['tr']['td']
                        forslag.append(resultat)
                    except:
                        try:
                            for entry in votering_sammanfattning['table']['tr']:
                                td = entry.get('td')
                                if isinstance(td, list) and len(td) > 0 and td[0] == 'Totalt':
                                    resultat = [manglad_forslag_text] + td[1:]
                                    forslag.append(resultat)
                                    break
                        except:
                            logging.debug("Could not parse votering_sammanfattning: %s", votering_sammanfattning)
                else:
                    #Sometimes there's multiple voteringar, for motiv or something. But we're only interested in 'sakfrågan'
                    arr = votering_sammanfattning['table']
                    for v in arr:
                        if 'caption' in v and 'b' in v['caption']:
                            if 'sakfrågan' in v['caption']['b']:
                                td = v['tfooter']['tr']['td']
                                resultat = [manglad_forslag_text] + td
                                forslag.append(resultat)

            # Calculate passed from vote data in forslag
            passed = None
            if not upcoming and forslag:
                try:
                    passed = int(forslag[-1][1]) > int(forslag[-1][2])
                except (ValueError, TypeError):
                    pass

            # Parse documents in forslag and collect them with forslag number
            docs = parse_dok_in_forslag(forslag_title, passed)
            for doc in docs:
                doc['forslag_number'] = forslag_counter
            all_dok_forslag.extend(docs)
            forslag_counter += 1

        betank_json = {}
        betank_json['id'] = id
        betank_json['date'] = besluts_dag
        betank_json['title'] = title
        betank_json['motioner'] = motioner_ids
        betank_json['motioner_human_ids'] = motioner_human_ids
        betank_json['motioner_titles'] = motioner_titles
        betank_json['propositioner'] = propositioner_ids
        betank_json['propositioner_human_ids'] = propositioner_human_ids
        betank_json['propositioner_titles'] = propositioner_titles
        betank_json['forslag'] = forslag
        betank_json['human_id'] = human_id
        betank_json['detailed_vote_info'] = detailed_vote_infos
        betank_json['dok_forslag'] = all_dok_forslag
        return betank_json

    return None

def read_offset(key):
    """Read offset for a specific key from offset.txt"""
    offset_file = f'{PROJECT_ROOT}/scripts/offset.txt'
    try:
        with open(offset_file, 'r') as f:
            for line in f:
                if line.startswith(f'{key}='):
                    return line.strip().split('=', 1)[1]
    except FileNotFoundError:
        pass
    return None

def write_offset(key, value):
    """Write/update offset for a specific key in offset.txt"""
    offset_file = f'{PROJECT_ROOT}/scripts/offset.txt'
    lines = []
    found = False
    try:
        with open(offset_file, 'r') as f:
            lines = f.readlines()
    except FileNotFoundError:
        pass

    with open(offset_file, 'w') as f:
        for line in lines:
            if line.startswith(f'{key}='):
                f.write(f'{key}={value}\n')
                found = True
            else:
                f.write(line)
        if not found:
            f.write(f'{key}={value}\n')

def get_motioner(conn):
    # For downloading motioner not yet connected to betankande
    default_from_date = datetime.now().strftime('2020-01-01')

    # Read saved offset (last publicerad date) or use default
    saved_from_date = read_offset('motioner_from_date')
    from_date = saved_from_date if saved_from_date else default_from_date

    url = f'https://data.riksdagen.se/dokumentlista/?sok=&doktyp=mot&rm=&from={from_date}&sort=datum&sortorder=asc&utformat=json&a=s'

    result = requests.get(url, timeout=10, verify=True).json()
    tot_pages = min(int(result['dokumentlista']['@sidor']), 500)  # API limit: 500 pages * 20 = 10,000
    logging.info('Fetching motioner: %d pages from date %s', tot_pages, from_date)

    count = 0
    latest_date = None
    for page in range(1, tot_pages + 1):
        logging.info('Downloading motioner page %d of %d', page, tot_pages)
        for _ in range(5):
            try:
                response = requests.get(f'{url}&p={page}', timeout=10, verify=True)
                response.raise_for_status()
                dokuments = response.json()['dokumentlista']['dokument']
                break
            except Exception:
                time.sleep(1)
                continue
        else:
            logging.warning('Failed to fetch motioner page %d', page)
            continue
        for dok in dokuments:
            pub_date = parse_date(dok.get('publicerad'))
            num_yrkanden = extract_num_yrkanden(dok)
            motion = {
                'motionId': dok['id'],
                'title': dok['titel'],
                'motionHumanId': dok['rm'] + ':' + dok['beteckning'],
                'author': dok.get('undertitel'),
                'publicerad': pub_date,
                'organ': dok.get('organ'),
                'numYrkanden': num_yrkanden,
            }
            db.insert_motion(conn, motion)
            count += 1
            if pub_date and (latest_date is None or pub_date > latest_date):
                latest_date = pub_date

    # Save latest date for next run
    if latest_date:
        write_offset('motioner_from_date', latest_date)
        logging.info('Saved offset: motioner_from_date=%s', latest_date)

    logging.info('Total motioner inserted: %d', count)

    if tot_pages < int(result['dokumentlista']['@sidor']):
        # We reached 500 limit, keep going
        get_motioner(conn)


def get_propositioner(conn):
    # For downloading propositioner
    default_from_date = datetime.now().strftime('2020-01-01')

    # Read saved offset (last publicerad date) or use default
    saved_from_date = read_offset('propositioner_from_date')
    from_date = saved_from_date if saved_from_date else default_from_date

    url = f'https://data.riksdagen.se/dokumentlista/?sok=&doktyp=prop&rm=&from={from_date}&sort=datum&sortorder=asc&utformat=json&a=s'

    result = requests.get(url, timeout=10, verify=True).json()
    tot_pages = min(int(result['dokumentlista']['@sidor']), 500)  # API limit: 500 pages * 20 = 10,000
    logging.info('Fetching propositioner: %d pages from date %s', tot_pages, from_date)

    count = 0
    latest_date = None
    for page in range(1, tot_pages + 1):
        logging.info('Downloading propositioner page %d of %d', page, tot_pages)
        for _ in range(5):
            try:
                response = requests.get(f'{url}&p={page}', timeout=10, verify=True)
                response.raise_for_status()
                dokuments = response.json()['dokumentlista']['dokument']
                break
            except Exception:
                time.sleep(1)
                continue
        else:
            logging.warning('Failed to fetch propositioner page %d', page)
            continue

        for dok in dokuments:
            pub_date = parse_date(dok.get('publicerad'))
            num_yrkanden = extract_num_yrkanden(dok)
            prop = {
                'propId': dok['id'],
                'title': dok['titel'],
                'propHumanId': dok['rm'] + ':' + dok['beteckning'],
                'publicerad': pub_date,
                'organ': dok.get('organ'),
                'numYrkanden': num_yrkanden,
            }
            db.insert_proposition(conn, prop)
            count += 1
            if pub_date and (latest_date is None or pub_date > latest_date):
                latest_date = pub_date

    # Save latest date for next run
    if latest_date:
        write_offset('propositioner_from_date', latest_date)
        logging.info('Saved offset: propositioner_from_date=%s', latest_date)

    logging.info('Total propositioner inserted: %d', count)



def year_to_prefix(year: int) -> str:
    # Map 2024 → 'HC', 2023 → 'HB', 2022 → 'HA', etc.
    #Does not work for years earlier than 2022. Maybe 2021 should be mapped to GZ or something?
    return 'HA' + chr(ord('A') + (year - 2022))  # adjust base year if needed



def subtract_days(date_str, days):
    """Subtract days from a date string, return new date string. Rounds down for safety."""
    from datetime import timedelta
    dt = datetime.strptime(date_str, '%Y-%m-%d')
    new_dt = dt - timedelta(days=days)
    return new_dt.strftime('%Y-%m-%d')

def get_beslutade_betanks(conn):
    #Gets all relevant information about beslutade betanks and saves it to db
    default_from_date = datetime.now().strftime('2020-01-01')
    # Read saved offset or use default
    saved_from_date = read_offset('beslutade_betanks_from_date')
    from_date = saved_from_date if saved_from_date else default_from_date

    # Use ASC sorting to process oldest first, allows continuing from offset
    url = f'https://data.riksdagen.se/dokumentlista/?sok=&doktyp=bet&dokstat=beslutade&rm=&from={from_date}&sort=datum&sortorder=asc&utformat=json&a=s'
    result = requests.get(url, timeout=10, verify=True).json()
    tot = min(int(result['dokumentlista']['@sidor']), 500)  # API limit: 500 pages * 20 = 10,000
    logging.info('Fetching beslutade betänkanden: %d pages from date %s', tot, from_date)

    dokuments_list = []
    inserted_count = 0
    latest_date = None

    for page in range(1, tot + 1):
        logging.info('Downloading betänkanden page %d of %d', page, tot)
        dokuments = get_betank_dokuments(url, page)
        if not dokuments:
            continue
        dokuments_list.append(dokuments)
        for dokument in dokuments:
            # Track the latest besluts_dag we've seen
            besluts_dag = dokument.get('beslutsdag')
            if besluts_dag:
                besluts_dag_date = besluts_dag.split(' ')[0]
                if latest_date is None or besluts_dag_date > latest_date:
                    latest_date = besluts_dag_date

            betank_json = get_betank_details(dokument)
            if betank_json == None:
                continue
            betank_json['upcoming'] = False
            db.insert_betank(conn, betank_json)
            inserted_count += 1
            for votes in betank_json["detailed_vote_info"]:
                for single_vote in votes: #349 entries here
                    #All ledamot info is stored in the vote. Insert the ledamot in case it doesn't exist already (maybe they retired since this vote)
                    #we will not have profile pic unfortunately
                    single_vote["profilePicUrl"] = None
                    db.insert_ledamot_dont_overwrite(conn, single_vote)

                    db.insert_vote_info(conn, betank_json['id'], single_vote)

            # Insert dok_forslag entries
            for dok_forslag in betank_json.get('dok_forslag', []):
                db.insert_dok_forslag(conn, betank_json['id'], dok_forslag['forslag_number'], dok_forslag)

    # Save latest date minus 120 days for safety (round down to not miss anything).
    # The gap between datum (publication) and beslutsdag (decision) can be up to ~99 days
    # and the API 'from' parameter filters by datum, not beslutsdag.
    if latest_date:
        safe_date = subtract_days(latest_date, 120)
        write_offset('beslutade_betanks_from_date', safe_date)
        logging.info('Saved offset: beslutade_betanks_from_date=%s (latest was %s)', safe_date, latest_date)

    logging.info('Inserted %d betänkanden', inserted_count)
    return dokuments_list

def get_upcoming_betanks(conn):
    #Gets all relvant information about beslutade betanks and saves it to file
    #We get a maximum of 20 betanks per request so we have to make multiple rqeuests
    current_date = datetime.now().strftime('%Y-%m-%d')
    current_year = datetime.now().strftime('%Y')
    last_year = str(int(datetime.now().strftime('%Y')) - 1)
    last_year_date = current_date.replace(current_year, last_year)
    url = f'https://data.riksdagen.se/dokumentlista/?sok=&doktyp=bet&dokstat=för+avgörande&from={last_year_date}&sort=datum&sortorder=desc&utformat=json&a=s'
    result = requests.get(url, timeout = 10, verify=True).json()
    tot = min(int(result['dokumentlista']['@sidor']), 500)  # API limit: 500 pages * 20 = 10,000

    for page in range(1, tot + 1):
        logging.info('Downloading upcoming betänkanden page %d of %d', page, tot)
        dokuments = get_betank_dokuments(url, page)
        for dokument in dokuments:
            betank_json = get_betank_details(dokument, upcoming=True)
            if betank_json == None:
                continue
            betank_json['upcoming'] = True
            db.insert_betank(conn, betank_json)

            # Insert dok_forslag entries
            for dok_forslag in betank_json.get('dok_forslag', []):
                db.insert_dok_forslag(conn, betank_json['id'], dok_forslag['forslag_number'], dok_forslag)

def get_betank_dokuments(url, page):
    for _ in range(0,5):
        try:
            response = requests.get(f'{url}&p={page}', timeout = 10, verify=True)
            response.raise_for_status()

            result = response.json()

            return result['dokumentlista']['dokument']

        except Exception:
            time.sleep(1)
            continue

printed_betanks = []
if __name__ == '__main__':
    from projects.logging_setup import setup_logging
    setup_logging()

    dotenv = dotenv_values("../.env")
    config = {
        'user': dotenv.get("DB_USER"),
        'password': dotenv.get("DB_PASSWORD"),
        'host': dotenv.get("DB_HOST"),
        'port': int(dotenv.get("DB_PORT")),
        'database': dotenv.get("DB_NAME"),
        'charset':"utf8mb4"
    }

    conn = db.connect(config)
    logging.info('Downloading motioner')
    get_motioner(conn)
    logging.info('Downloading propositioner')
    get_propositioner(conn)
    ledamoter = get_ledamoter()
    for ledamot in ledamoter:
        db.insert_ledamot(conn, ledamot)

    printed_betanks = []
    logging.info('Downloading upcoming betänkanden')
    get_upcoming_betanks(conn)
    logging.info('Downloading decided betänkanden')
    get_beslutade_betanks(conn)
    logging.info('Download complete')
    uservoted_deletions = db.delete_uservoted_from_finished_betanks(conn)
    logging.info('Deleted %d entries from user_voted', uservoted_deletions)
    conn.close()
