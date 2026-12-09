/**
 * Dati realistici per i test: nomi e cognomi italiani e titoli di missioni plausibili,
 * al posto di stringhe casuali. Ogni worker di Playwright parte da un indice diverso,
 * cosi' nella stessa esecuzione i valori non si ripetono.
 */
const FIRST_NAMES = [
  'Giulia', 'Marco', 'Sara', 'Luca', 'Chiara', 'Andrea', 'Francesca', 'Matteo', 'Martina', 'Davide',
  'Alessia', 'Simone', 'Elena', 'Lorenzo', 'Valentina', 'Gabriele', 'Federica', 'Riccardo', 'Ilaria', 'Stefano',
  'Roberta', 'Antonio', 'Paola', 'Salvatore', 'Serena', 'Vincenzo', 'Claudia', 'Pasquale', 'Teresa', 'Gennaro',
];
const LAST_NAMES = [
  'Esposito', 'Russo', 'Romano', 'Ferrari', 'Colombo', 'Ricci', 'Marino', 'Greco', 'Bruno', 'Gallo',
  'Conti', 'De Luca', 'Costa', 'Giordano', 'Mancini', 'Rizzo', 'Lombardi', 'Moretti', 'Barbieri', 'Fontana',
  'Santoro', 'Mariani', 'Rinaldi', 'Caruso', 'Ferrara', 'Galli', 'Martini', 'Leone', 'Longo', 'Gentile',
];
const MISSION_TITLES = [
  'Caccia al tesoro', 'Passeggiata fotografica', 'Enigma del campanile', 'Sulle tracce dei murales',
  'Alla scoperta dei cortili', 'Sfida del tramonto', 'Il percorso dei presepi', 'Mercati e sapori',
  'Le scale nascoste', 'Indovinelli tra le fontane', 'Il giro delle chiese', 'Ritratti di quartiere',
];
const PLACES = [
  'al Vomero', 'a Posillipo', 'ai Quartieri Spagnoli', 'a Chiaia', 'al Rione Sanita', 'a Mergellina',
  'al Centro Storico', 'a Fuorigrotta', 'a Capodimonte', 'al Borgo Marinari', 'a San Lorenzo', 'a Materdei',
  'a Bagnoli', 'al Porto', 'a Montesanto',
];

const worker = Number(process.env.TEST_PARALLEL_INDEX ?? 0);
let personCounter = worker * 400;
let titleCounter = worker * 90;

export interface Person {
  firstName: string;
  lastName: string;
  nickname: string;
  email: string;
}

/** Persona successiva: "Giulia Esposito" -> nickname "giulia.esposito". */
export function nextPerson(): Person {
  const i = personCounter++;
  const firstName = FIRST_NAMES[i % FIRST_NAMES.length];
  const lastName = LAST_NAMES[Math.floor(i / FIRST_NAMES.length) % LAST_NAMES.length];
  const round = Math.floor(i / (FIRST_NAMES.length * LAST_NAMES.length));
  const nickname = `${slug(firstName)}.${slug(lastName)}${round > 0 ? '.' + round : ''}`;
  return { firstName, lastName, nickname, email: `${nickname}@esempio.it` };
}

/** Titolo successivo, unico nell'esecuzione: "Caccia al tesoro al Vomero". */
export function nextMissionTitle(): string {
  const i = titleCounter++;
  const title = MISSION_TITLES[i % MISSION_TITLES.length];
  const place = PLACES[Math.floor(i / MISSION_TITLES.length) % PLACES.length];
  return `${title} ${place}`;
}

function slug(value: string): string {
  return value.toLowerCase().replace(/[^a-z]/g, '');
}
