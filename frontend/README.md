# The LMS Academy website

React 19 with Vite, in JavaScript. It talks only to `lms-service`.

```
npm install
npm run dev      the website on http://localhost:3000
npm run lint     looks for mistakes in the code
npm run build    makes the finished files in dist/
```

## Where things are (`src/`)

| File | What it does |
|---|---|
| `main.jsx` | Starts React |
| `App.jsx` | Which address shows which page, for visitors and for each role |
| `api.js` | Every call to the backend, and renewing the login when it runs out |
| `strings.js` | Every text of the website, in English and Arabic |
| `index.css` | The whole look: colours, light and dark, sizes, movement |
| `useLoad.js`, `useForm.js` | Loading data, and sending a form with its error messages |
| `...Page.jsx` | One file for each page |

The rules of the look are in [DESIGN.md](../DESIGN.md).

## In production

`Dockerfile` builds the files and puts them in nginx. `nginx.conf` sends them out, passes `/api` on to the backend,
slows down too many logins, and tells browsers to run only our own scripts.
