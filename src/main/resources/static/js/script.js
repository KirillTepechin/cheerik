async function like(id) {
    const countEl = document.getElementById('post-' + id);
    if (!countEl || countEl.dataset.busy === '1') {
        return;
    }
    countEl.dataset.busy = '1';
    const button = countEl.closest('.like-btn');
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
    const headers = {'Content-Type': 'application/json'};
    if (csrfToken && csrfHeader) {
        headers[csrfHeader] = csrfToken;
    }
    try {
        const response = await fetch('/like', {
            method: 'POST',
            headers: headers,
            body: JSON.stringify({id: id})
        });
        if (!response.ok) {
            throw new Error('Ошибка запроса: ' + response.status);
        }
        const data = await response.json();
        countEl.textContent = data.count;
        if (button) {
            button.classList.toggle('liked', data.color === 'red');
        }
    } catch (e) {
        console.error(e);
    } finally {
        delete countEl.dataset.busy;
    }
}
