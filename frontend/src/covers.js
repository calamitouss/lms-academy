// picked by the words in the title
const COVERS = [
  { name: 'sql', words: /sql|database/i, keyword: 'SELECT', code: 'SELECT title\nFROM books\nWHERE year > 2020\nORDER BY title;' },
  { name: 'spring', words: /spring|api|backend/i, keyword: '@Get', code: '@GetMapping("/books")\nList<Book> all() {\n  return books.findAll();\n}' },
  { name: 'git', words: /\bgit/i, keyword: 'git', code: 'git switch -c my-idea\ngit add .\ngit commit -m "Try it"\ngit push' },
  { name: 'java', words: /java|programming/i, keyword: 'for', code: 'for (int i = 10; i > 0; i--) {\n  print(i);\n}\nprint("Go!");' },
]

export const getCover = (title) =>
  COVERS.find(({ words }) => words.test(title)) ?? { name: 'other', keyword: title.slice(0, 1), code: null }

export const coverClass = (title) => `cover-${getCover(title).name}`
