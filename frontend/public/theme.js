// Runs before the page is painted, so dark mode does not start with a white flash.
// Its own file, because the server forbids scripts inside the page (see nginx.conf).
document.documentElement.dataset.theme = localStorage.getItem('chosenTheme') === 'dark' ? 'dark' : 'light'
