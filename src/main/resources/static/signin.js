const note = document.querySelector('#error');
if (location.search === '?error') note.textContent = 'Check your role and password.';
if (location.search === '?expired') note.textContent = 'Your session ended. Sign in again.';
fetch('/session',{cache:'no-store'}).then(response => response.json()).then(session => {
    if (session.user) return location.replace('/');
    document.querySelector('[name=_csrf]').value = session.csrf;
    document.querySelector('button').disabled = false;
}).catch(() => {note.textContent='Bank is unavailable. Restart the server and reload this page.'});
