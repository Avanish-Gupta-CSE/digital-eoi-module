// The only script of the application (bank CSP: nothing inline). Loaded with "defer".
'use strict';
const all = (selector, root = document) => root.querySelectorAll(selector);
let added = 0;
let dirty = false;
let typedAt = 0;

// A dashboard row shows when it matches both the chosen tile and the search box.
function filterRows() {
    const status = document.querySelector('.tile.on').dataset.filter;
    const text = document.querySelector('[data-search]').value.toLowerCase();
    all('tr[data-row]').forEach(row => {
        row.hidden = !row.dataset.row.includes(status) || !row.textContent.toLowerCase().includes(text);
    });
}

// Indian grouping and crore, shown under every rupee box.
function hint(input) {
    if (input.dataset.type !== 'MONEY') return;
    const value = Number(input.value.replaceAll(',', ''));
    let note = input.parentElement.querySelector('.money');
    if (!note) input.parentElement.append(note = Object.assign(document.createElement('small'), { className: 'money' }));
    note.textContent = input.value && Number.isFinite(value)
        ? `₹ ${value.toLocaleString('en-IN')} · ${(value / 1e7).toFixed(2)} crore` : '';
}

document.addEventListener('click', event => {
    const button = event.target.closest('button');
    if (!button) return;
    if (button.matches('.add')) {
        // The template just before the button, with a fresh row number.
        const template = button.previousElementSibling;
        const rows = template.previousElementSibling;
        rows.insertAdjacentHTML('beforeend', template.innerHTML.replaceAll(`__${template.dataset.key}__`, `n${++added}`));
        rows.lastElementChild.querySelector('input:not([type=hidden]), select').focus();
        dirty = true;
    } else if (button.matches('.remove')) {
        button.closest('.item').remove();
        dirty = true;
    } else if ('print' in button.dataset) {
        window.print();
    } else if ('filter' in button.dataset) {
        all('.tile').forEach(tile => tile.classList.toggle('on', tile === button));
        filterRows();
    }
});

document.addEventListener('input', event => {
    const input = event.target;
    if (input.matches('[data-search]')) {
        filterRows();
    } else if (input.closest('form[data-guard]')) {
        dirty = true;
        typedAt = Date.now();
        hint(input);
    }
});

document.addEventListener('change', event => {
    if (event.target.matches('[data-submit]')) event.target.form.submit();
});

// Ask before a destructive post (in the page's own dialog), and before leaving with unsaved typing.
let confirmed = false;
document.addEventListener('submit', event => {
    const { target: form, submitter } = event;
    if (form.method === 'dialog') return;
    const question = submitter?.dataset.confirm || form.dataset.confirm;
    if (!question || confirmed) {
        confirmed = dirty = false;
        return;
    }
    event.preventDefault();
    const dialog = document.getElementById('confirm');
    dialog.querySelector('p').textContent = question;
    dialog.returnValue = '';
    dialog.onclose = () => {
        if (dialog.returnValue !== 'yes') return;
        confirmed = true;
        form.requestSubmit(submitter);
    };
    dialog.showModal();
});
window.addEventListener('beforeunload', event => { if (dirty) event.preventDefault(); });

// A long Part must not lose its typing to the 30 minute idle timeout: while the officer is
// typing, tell the server every few minutes. An idle page still times out.
const FIVE_MINUTES = 5 * 60 * 1000;
setInterval(() => { if (Date.now() - typedAt < FIVE_MINUTES) fetch(location.href, { cache: 'no-store' }); }, FIVE_MINUTES);

all('input[data-type=MONEY]').forEach(hint);
