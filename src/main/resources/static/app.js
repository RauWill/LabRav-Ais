'use strict';
const $ = id => document.getElementById(id), statuses = { NEW: 'Новый', PAID: 'Оплачен', SHIPPED: 'Отправлен', DELIVERED: 'Доставлен', CANCELLED: 'Отменён' };
let isAdmin = false;
let editingId = null;
let token = sessionStorage.getItem('orderly_token') || '', orders = [], register = false, selected = null;
const money = n => Number(n).toLocaleString('ru-RU', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const date = s => new Date(s).toLocaleString('ru-RU');
function el(tag, text, cls) {
    const e = document.createElement(tag);
    if (text !== undefined) {
        e.textContent = text;
    }
    if (cls) {
        e.className = cls;
    }
    return e;
}
function error(id, msg = '') {
    $(id).textContent = msg;
}
async function api(path, method = 'GET', body) {
    let r;
    try {
        r = await fetch('/api' + path, { method, headers: { ...(token ? { Authorization: 'Bearer ' + token } : {}), ...(body ? { 'Content-Type': 'application/json' } : {}) }, ...(body ? { body: JSON.stringify(body) } : {}) });
    }
    catch {
        throw Error('Нет связи с сервером. Проверьте запуск приложения.');
    }
    if (r.status === 204) {
        return;
    }
    const data = await r.json().catch(() => null);
    if (!r.ok) {
        if (r.status === 401 && token) {
            signOut();
            throw Error('Сессия завершена. Войдите снова.');
        }
        throw Error(data?.message || data?.error || 'Ошибка запроса: ' + r.status);
    }
    return data;
}
function signOut() {
    token = '';
    sessionStorage.removeItem('orderly_token');
    orders = [];
    selected = null;
    isAdmin = false;
    editingId = null;
    for (const d of document.querySelectorAll('dialog[open]'))
        d.close();
    $('workspace').hidden = true;
    $('auth').hidden = false;
    $('password').value = '';
    $('confirmPassword').value = '';
    error('authError');
}
async function enter() {
    const user = await api('/auth/me');
    $('profileName').textContent = user.username;
    $('avatar').textContent = user.username[0].toUpperCase();
    $('auth').hidden = true;
    $('workspace').hidden = false;
    isAdmin = user.role === 'ROLE_ADMIN';
    $('profileRole').textContent = isAdmin ? 'ADMIN' : 'USER';
    $('pageTitle').textContent = isAdmin ? 'Все заказы' : 'Создать заказ';
    $('pageSubtitle').textContent = isAdmin ? 'Управляйте заказами всех пользователей.' : 'Вы можете создавать новые заказы.';
    $('adminStats').hidden = !isAdmin;
    $('adminPanel').hidden = !isAdmin;
    $('navOrders').hidden = !isAdmin;
    $('userPanel').hidden = isAdmin;
    $('userNotice').textContent = '';
    if (isAdmin) {
        await load();
    }
}
$('toggleAuth').onclick = () => {
    register = !register;
    $('authTitle').textContent = register ? 'Создать аккаунт' : 'Вход в аккаунт';
    $('authSubtitle').textContent = register ? 'Зарегистрируйтесь, чтобы управлять заказами.' : 'Введите данные для доступа к заказам.';
    $('authSubmit').textContent = register ? 'Зарегистрироваться' : 'Войти';
    $('toggleAuth').textContent = register ? 'Уже есть аккаунт? Войти' : 'Нет аккаунта? Зарегистрироваться';
    $('username').minLength = register ? 3 : 0;
    $('password').minLength = register ? 6 : 0;
    $('password').maxLength = 100;
    $('password').autocomplete = register ? 'new-password' : 'current-password';
    $('confirmPasswordLabel').hidden = !register;
    $('confirmPassword').disabled = !register;
    $('confirmPassword').required = register;
    $('confirmPassword').value = '';
    error('authError');
};
$('authForm').onsubmit = async (e) => {
    e.preventDefault();
    error('authError');
    $('authSubmit').disabled = true;
    try {
        const body = { username: $('username').value.trim(), password: $('password').value };
        if (register) {
            const confirmPassword = $('confirmPassword').value;
            if (body.password !== confirmPassword) {
                throw Error('Пароли не совпадают');
            }
            await api('/auth/register', 'POST', { ...body, confirmPassword });
            $('toggleAuth').click();
        }
        const data = await api('/auth/login', 'POST', body);
        token = data.accessToken;
        sessionStorage.setItem('orderly_token', token);
        await enter();
        $('password').value = '';
    }
    catch (e) {
        error('authError', e.message);
    }
    finally {
        $('authSubmit').disabled = false;
    }
};
$('logout').onclick = signOut;
for (const [key, label] of Object.entries(statuses)) {
    $('filter').append(new Option(label, key));
    $('detailStatus').append(new Option(label, key));
}
async function load() {
    if (!isAdmin) {
        return;
    }
    error('notice', 'Загрузка…');
    try {
        orders = await api('/orders');
        render();
        error('notice');
    }
    catch (e) {
        error('notice', e.message);
    }
}
function render() {
    $('count').textContent = orders.length;
    $('activeCount').textContent = orders.filter(o => ['NEW', 'PAID', 'SHIPPED'].includes(o.status)).length;
    $('deliveredCount').textContent = orders.filter(o => o.status === 'DELIVERED').length;
    $('amount').textContent = money(orders.filter(o => o.status !== 'CANCELLED').reduce((s, o) => s + Number(o.totalAmount), 0));
    const q = $('search').value.trim().toLowerCase(), f = $('filter').value;
    const list = orders.filter(o => (!f || o.status === f) && (!q || String(o.id).includes(q) || o.items.some(i => i.productName.toLowerCase().includes(q))));
    $('orders').replaceChildren();
    $('empty').hidden = !!list.length;
    $('resultCount').textContent = `Показано: ${list.length} из ${orders.length}`;
    for (const o of list) {
        const tr = el('tr');
        tr.append(el('td', '#' + o.id), el('td', o.username), el('td', date(o.createdAt)));
        const st = el('td');
        st.append(el('span', statuses[o.status] || o.status, 'pill ' + o.status));
        tr.append(st, el('td', money(o.totalAmount)));
        const td = el('td'), b = el('button', 'Подробнее', 'secondary');
        b.onclick = () => detail(o.id);
        td.append(b);
        tr.append(td);
        $('orders').append(tr);
    }
}
$('search').oninput = render;
$('filter').onchange = render;
$('refresh').onclick = load;
$('navOrders').onclick = () => window.scrollTo({ top: 0, behavior: 'smooth' });
function addItem(item) {
    const row = el('div', undefined, 'item');
    for (const [label, cls, type, val, min, step] of [['Название товара', 'product', 'text', ''], ['Количество', 'quantity', 'number', '1', '1', '1'], ['Цена', 'price', 'number', '0', '0', '0.01']]) {
        const l = el('label', label), i = el('input');
        i.className = cls;
        i.type = type;
        i.value = item && typeof item === 'object' && 'productName' in item ? ({ product: item.productName, quantity: item.quantity, price: item.unitPrice }[cls]) : val;
        i.required = true;
        if (min !== undefined) {
            i.min = min;
        }
        if (step) {
            i.step = step;
        }
        if (type === 'text') {
            i.placeholder = 'Например, ноутбук';
        }
        i.oninput = total;
        l.append(i);
        row.append(l);
    }
    const b = el('button', '×', 'secondary');
    b.type = 'button';
    b.setAttribute('aria-label', 'Удалить товар');
    b.onclick = () => {
        if ($('items').children.length > 1) {
            row.remove();
            total();
        }
    };
    row.append(b);
    $('items').append(row);
    total();
}
function total() {
    $('orderTotal').textContent = money([...$('items').children].reduce((s, r) => s + Number(r.querySelector('.quantity').value) * Number(r.querySelector('.price').value), 0));
}
function openCreate() {
    editingId = null;
    $('createTitle').textContent = 'Новый заказ';
    $('orderSubmit').textContent = 'Создать заказ';
    $('items').replaceChildren();
    addItem();
    error('createError');
    $('createDialog').showModal();
}
$('userCreate').onclick = openCreate;
$('create').onclick = openCreate;
$('navCreate').onclick = openCreate;
$('addItem').onclick = addItem;
$('orderForm').onsubmit = async (e) => {
    e.preventDefault();
    const b = e.submitter;
    b.disabled = true;
    error('createError');
    try {
        const items = [...$('items').children].map(r => ({ productName: r.querySelector('.product').value.trim(), quantity: Number(r.querySelector('.quantity').value), unitPrice: Number(r.querySelector('.price').value) }));
        if (items.some(i => !i.productName)) {
            throw Error('Введите название каждого товара.');
        }
        if (editingId !== null) {
            await api('/orders/' + editingId, 'PUT', { items });
        }
        else {
            await api('/orders', 'POST', { items });
        }
        $('createDialog').close();
        editingId = null;
        if (isAdmin) {
            await load();
        }
        else {
            $('userNotice').textContent = 'Заказ успешно создан.';
        }
    }
    catch (e) {
        error('createError', e.message);
    }
    finally {
        b.disabled = false;
    }
};
async function detail(id) {
    try {
        selected = await api('/orders/' + id);
        const o = selected;
        $('detailTitle').textContent = 'Заказ #' + o.id;
        $('detailDate').textContent = date(o.createdAt);
        $('detailItems').replaceChildren();
        for (const i of o.items) {
            const row = el('div', undefined, 'detail-row'), name = el('div', i.productName);
            name.append(el('small', `${i.quantity} × ${money(i.unitPrice)}`));
            row.append(name, el('strong', money(i.lineTotal)));
            $('detailItems').append(row);
        }
        $('detailTotal').textContent = money(o.totalAmount);
        $('detailStatus').value = o.status;
        $('detailStatus').disabled = o.status === 'CANCELLED';
        $('saveStatus').disabled = o.status === 'CANCELLED';
        $('detailStatus').querySelector('[value=CANCELLED]').disabled = o.status === 'DELIVERED';
        error('detailError');
        $('detailDialog').showModal();
    }
    catch (e) {
        error('notice', e.message);
    }
}
$('editOrder').onclick = () => {
    if (!isAdmin || !selected) {
        return;
    }
    editingId = selected.id;
    $('detailDialog').close();
    $('createTitle').textContent = 'Редактирование заказа #' + editingId;
    $('orderSubmit').textContent = 'Сохранить изменения';
    $('items').replaceChildren();
    for (const item of selected.items) {
        addItem(item);
    }
    error('createError');
    $('createDialog').showModal();
};
$('saveStatus').onclick = async () => {
    const b = $('saveStatus');
    b.disabled = true;
    error('detailError');
    try {
        await api('/orders/' + selected.id + '/status', 'PATCH', { status: $('detailStatus').value });
        $('detailDialog').close();
        await load();
    }
    catch (e) {
        error('detailError', e.message);
    }
    finally {
        b.disabled = false;
    }
};
$('deleteOrder').onclick = async () => {
    if (!selected || !confirm('Удалить заказ #' + selected.id + '?')) {
        return;
    }
    const b = $('deleteOrder');
    b.disabled = true;
    try {
        await api('/orders/' + selected.id, 'DELETE');
        $('detailDialog').close();
        await load();
    }
    catch (e) {
        error('detailError', e.message);
    }
    finally {
        b.disabled = false;
    }
};
for (const b of document.querySelectorAll('[data-close]'))
    b.onclick = () => $(b.dataset.close).close();
if (token) {
    enter().catch(e => {
        signOut();
        error('authError', e.message);
    });
}
