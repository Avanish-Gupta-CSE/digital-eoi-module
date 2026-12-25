// The only script of the application (bank CSP: nothing inline). Loaded with "defer".
'use strict';
const all = (selector, root = document) => root.querySelectorAll(selector);
let added = 0;
let dirty = false;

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
        all('tr[data-row]').forEach(row => {
            row.hidden = button.dataset.filter !== '' && !row.dataset.row.includes(button.dataset.filter);
        });
    }
});

document.addEventListener('input', event => {
    const input = event.target;
    if (input.matches('[data-search]')) {
        const text = input.value.toLowerCase();
        all('tr[data-row]').forEach(row => { row.hidden = !row.textContent.toLowerCase().includes(text); });
    } else if (input.closest('form[data-guard]')) {
        dirty = true;
        hint(input);
    }
});

document.addEventListener('change', event => {
    if (event.target.matches('[data-submit]')) event.target.form.submit();
});

// Ask before a destructive post, and before leaving with unsaved typing.
document.addEventListener('submit', event => {
    const question = event.target.dataset.confirm;
    if (question && !window.confirm(question)) event.preventDefault();
    else dirty = false;
});
window.addEventListener('beforeunload', event => { if (dirty) event.preventDefault(); });

all('input[data-type=MONEY]').forEach(hint);
