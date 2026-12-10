/** Numero con il nome al singolare o al plurale: "1 missione", "3 missioni". */
export function count(n: number, one: string, many: string): string {
  return `${n} ${n === 1 ? one : many}`;
}
