const API = "http://localhost:4567";
let currentUser = "";
let currentAvatar = "";
let pendingImage = ""; // base64 image for compose

// ── TOKEN ─────────────────────────────────────────
function getToken() { return localStorage.getItem('mn_token'); }
function setToken(t) { localStorage.setItem('mn_token', t); }
function clearToken() { localStorage.removeItem('mn_token'); localStorage.removeItem('mn_avatar'); }

// ── DARK MODE ─────────────────────────────────────
function initDarkMode() {
  const saved = localStorage.getItem('mn_theme') || 'light';
  document.documentElement.setAttribute('data-theme', saved);
}

function toggleDarkMode() {
  const current = document.documentElement.getAttribute('data-theme');
  const next = current === 'dark' ? 'light' : 'dark';
  document.documentElement.setAttribute('data-theme', next);
  localStorage.setItem('mn_theme', next);
}

initDarkMode();

// ── UTILS ─────────────────────────────────────────
function $(id) { return document.getElementById(id); }

function toast(msg, duration = 2800) {
  let el = document.querySelector('.toast');
  if (!el) { el = document.createElement('div'); el.className = 'toast'; document.body.appendChild(el); }
  el.textContent = msg;
  el.classList.add('show');
  setTimeout(() => el.classList.remove('show'), duration);
}

function timeAgo(ms) {
  if (!ms) return '';
  const diff = Date.now() - Number(ms);
  const m = Math.floor(diff / 60000);
  if (m < 1) return 'just now';
  if (m < 60) return m + 'm ago';
  const h = Math.floor(m / 60);
  if (h < 24) return h + 'h ago';
  return Math.floor(h / 24) + 'd ago';
}

function formatTime(ms) {
  if (!ms) return '';
  const d = new Date(Number(ms));
  const now = new Date();
  const isToday = d.toDateString() === now.toDateString();
  if (isToday) return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  return d.toLocaleDateString([], { month: 'short', day: 'numeric' }) + ' ' + d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function initials(name) { return name ? name.substring(0, 2).toUpperCase() : '??'; }

function avatarColor(name) {
  const colors = [
    'linear-gradient(135deg,#f58529,#dd2a7b)',
    'linear-gradient(135deg,#8134af,#dd2a7b)',
    'linear-gradient(135deg,#0ea5e9,#8134af)',
    'linear-gradient(135deg,#1D9E75,#0ea5e9)',
    'linear-gradient(135deg,#f58529,#8134af)',
  ];
  let hash = 0;
  for (let c of (name || '')) hash = c.charCodeAt(0) + hash * 31;
  return colors[Math.abs(hash) % colors.length];
}

function makeAvatar(name, imgSrc = '', cls = 'avatar') {
  if (imgSrc) return `<div class="${cls}"><img src="${imgSrc}" alt="${name}"></div>`;
  return `<div class="${cls}" style="background:${avatarColor(name)}">${initials(name)}</div>`;
}

function highlightHashtags(text) {
  return (text || '').replace(/#(\w+)/g, '<span class="hashtag">#$1</span>');
}

async function api(path, body) {
  const opts = { method: body !== undefined ? 'POST' : 'GET', headers: {} };
  const token = getToken();
  if (token) opts.headers['Authorization'] = 'Bearer ' + token;
  if (body !== undefined) opts.body = body;
  const r = await fetch(API + path, opts);
  return r.json().catch(() => ({}));
}

// ── AUTH ──────────────────────────────────────────
async function loadCurrentUser() {
  if (!getToken()) { currentUser = ''; return; }
  const d = await api('/whoami');
  currentUser = d.user || '';
  currentAvatar = d.avatar || '';
}

function logout() {
  api('/logout').then(() => { clearToken(); window.location.href = 'login.html'; });
}

// ── IMAGE UPLOAD HELPERS ──────────────────────────
function fileToBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = e => resolve(e.target.result);
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
}

// Compose image picker
function triggerImagePicker() {
  const input = document.createElement('input');
  input.type = 'file';
  input.accept = 'image/*';
  input.onchange = async e => {
    const file = e.target.files[0];
    if (!file) return;
    if (file.size > 2 * 1024 * 1024) { toast('❌ Image too large (max 2MB)'); return; }
    const base64 = await fileToBase64(file);
    pendingImage = base64;
    showImagePreview(base64);
  };
  input.click();
}

function showImagePreview(src) {
  let preview = $('compose-image-preview');
  if (!preview) {
    preview = document.createElement('div');
    preview.id = 'compose-image-preview';
    preview.className = 'compose-image-preview';
    const composeInner = document.querySelector('.compose-inner');
    if (composeInner) composeInner.insertBefore(preview, document.querySelector('.compose-footer'));
  }
  preview.innerHTML = `
    <img src="${src}" alt="preview">
    <button class="remove-img" onclick="removeImage()">✕</button>
  `;
}

function removeImage() {
  pendingImage = '';
  const preview = $('compose-image-preview');
  if (preview) preview.remove();
}

// Profile pic upload
function triggerAvatarUpload() {
  const input = document.createElement('input');
  input.type = 'file';
  input.accept = 'image/*';
  input.onchange = async e => {
    const file = e.target.files[0];
    if (!file) return;
    if (file.size > 1 * 1024 * 1024) { toast('❌ Image too large (max 1MB)'); return; }
    toast('Uploading...');
    const base64 = await fileToBase64(file);
    const r = await api('/upload-avatar', base64);
    if (r.status === 'ok') {
      currentAvatar = base64;
      localStorage.setItem('mn_avatar', base64);
      toast('✅ Profile photo updated!');
      updateSidebarAvatar();
      // Update profile page avatar if on profile
      const profileAv = $('profile-avatar');
      if (profileAv) {
        profileAv.innerHTML = `<img src="${base64}" alt="${currentUser}"><div class="profile-avatar-edit">📷</div>`;
      }
    }
  };
  input.click();
}

function updateSidebarAvatar() {
  const el = $('sidebar-avatar');
  if (!el) return;
  if (currentAvatar) {
    el.innerHTML = `<img src="${currentAvatar}" alt="${currentUser}">`;
    el.style.background = 'none';
  } else {
    el.textContent = initials(currentUser);
    el.style.background = avatarColor(currentUser);
  }
}

// ── POSTS ─────────────────────────────────────────
async function loadPosts() {
  const posts = await api('/posts');
  renderPosts(posts, $('posts'));
}

function renderPosts(posts, container) {
  if (!container) return;
  if (!posts || posts.length === 0) {
    container.innerHTML = `<div class="empty-state"><div class="empty-icon">📭</div><div class="empty-title">Nothing here yet</div><div class="empty-text">Be the first to post something!</div></div>`;
    return;
  }
  container.innerHTML = posts.map(p => renderPost(p)).join('');
}

// Cache avatars
const avatarCache = {};
async function getAvatarCached(username) {
  if (avatarCache[username] !== undefined) return avatarCache[username];
  return '';
}

function renderPost(p) {
  const liked = p.liked;
  const av = p.user === currentUser ? currentAvatar : '';
  const commentsHTML = (p.comments || []).map(c => `
    <div class="comment-item">
      ${makeAvatar(c.user, '', 'avatar')}
      <div><span class="comment-author">@${c.user}</span> <span class="comment-text">${c.text}</span><span class="text-muted text-sm" style="margin-left:6px">${timeAgo(c.time)}</span></div>
    </div>`).join('');

  const imageHTML = p.image ? `
    <div class="post-image" onclick="openLightbox('${p.image.replace(/'/g, "\\'")}')">
      <img src="${p.image}" alt="post image" loading="lazy">
    </div>` : '';

  return `
  <div class="post-card" id="post-${p.id}">
    <div class="post-header">
      ${makeAvatar(p.user, av)}
      <div class="post-meta">
        <div class="post-username" onclick="openProfile('${p.user}')">${p.user}</div>
        <div class="post-handle">@${p.user.toLowerCase()} · ${timeAgo(p.time)}</div>
      </div>
      ${p.user === currentUser ? `<button class="btn-ghost btn-sm" onclick="deletePost(${p.id})" style="margin-left:auto;font-size:16px;border:none;background:none;cursor:pointer;color:var(--muted);padding:4px 8px;border-radius:8px" title="Delete">🗑</button>` : ''}
    </div>
    ${p.content ? `<div class="post-content">${highlightHashtags(p.content)}</div>` : ''}
    ${imageHTML}
    <div class="post-actions">
      <button class="action-btn ${liked ? 'liked' : ''}" onclick="toggleLike(${p.id})">
        <span class="heart-icon">${liked ? '❤️' : '🤍'}</span> ${p.likes}
      </button>
      <button class="action-btn" onclick="toggleComments(${p.id})">
        💬 ${(p.comments || []).length}
      </button>
      <button class="action-btn" onclick="sharePost('${p.user}', \`${(p.content||'').replace(/`/g,'').replace(/\\/g,'')}\`)">
        ↗ Share
      </button>
    </div>
    <div class="comments-section" id="comments-${p.id}" style="display:none">
      <div id="comment-list-${p.id}">${commentsHTML}</div>
      <div class="comment-form">
        ${makeAvatar(currentUser, currentAvatar)}
        <input class="comment-input" id="comment-input-${p.id}" placeholder="Add a comment..." onkeydown="if(event.key==='Enter')submitComment(${p.id})">
        <button class="btn btn-primary btn-sm" onclick="submitComment(${p.id})">Post</button>
      </div>
    </div>
  </div>`;
}

function toggleComments(id) {
  const el = $('comments-' + id);
  if (el) el.style.display = el.style.display === 'none' ? 'block' : 'none';
}

async function toggleLike(id) {
  await api('/like', String(id));
  loadPosts();
}

async function deletePost(id) {
  if (!confirm('Delete this post?')) return;
  await api('/delete', String(id));
  toast('Post deleted');
  loadPosts();
}

async function createPost() {
  const el = $('compose-text');
  const content = el ? el.value.trim() : '';
  if (!content && !pendingImage) { toast('Write something or add an image!'); return; }
  if (!currentUser) { toast('Please log in first'); return; }
  const body = pendingImage ? content + '|||' + pendingImage : content;
  const r = await api('/post', body);
  if (r.error) { toast('❌ ' + r.error); return; }
  if (el) el.value = '';
  removeImage();
  if ($('char-count')) $('char-count').textContent = '280';
  loadPosts();
  toast('✅ Posted!');
}

async function submitComment(postId) {
  const el = $('comment-input-' + postId);
  const text = el ? el.value.trim() : '';
  if (!text) return;
  await api('/comment', postId + ',' + text);
  el.value = '';
  loadPosts();
}

function sharePost(user, content) {
  if (navigator.clipboard) navigator.clipboard.writeText(`@${user}: ${content}`).then(() => toast('📋 Copied!'));
}

function updateCharCount() {
  const v = $('compose-text') ? $('compose-text').value : '';
  const el = $('char-count');
  if (el) { el.textContent = 280 - v.length; el.style.color = v.length > 260 ? 'var(--pink)' : ''; }
}

function insertHashtag() {
  const el = $('compose-text');
  if (el) { el.value += ' #'; el.focus(); }
}

// ── LIGHTBOX ──────────────────────────────────────
function openLightbox(src) {
  let lb = document.querySelector('.lightbox');
  if (!lb) {
    lb = document.createElement('div');
    lb.className = 'lightbox';
    lb.innerHTML = `<button class="lightbox-close" onclick="closeLightbox()">✕</button><img id="lightbox-img" src="" alt="image">`;
    lb.addEventListener('click', e => { if (e.target === lb) closeLightbox(); });
    document.body.appendChild(lb);
  }
  lb.querySelector('#lightbox-img').src = src;
  lb.classList.add('open');
  document.body.style.overflow = 'hidden';
}

function closeLightbox() {
  const lb = document.querySelector('.lightbox');
  if (lb) { lb.classList.remove('open'); document.body.style.overflow = ''; }
}

// ── FRIENDS ───────────────────────────────────────
async function addFriend(username) {
  const d = await api('/add-friend', username);
  if (d.error) { toast('❌ ' + d.error); return; }
  toast('✅ Friend added: @' + username);
  loadUsers(); loadFriends();
}

async function removeFriend(username) {
  await api('/remove-friend', username);
  toast('Removed @' + username);
  loadUsers(); loadFriends();
}

async function loadUsers() {
  const users = await api('/users');
  const container = $('suggest-users') || $('users-list');
  if (!container) return;
  if (!users || users.length === 0) {
    container.innerHTML = '<div class="text-muted text-sm" style="padding:8px 0">No other users yet.</div>';
    return;
  }
  container.innerHTML = users.map(u => `
    <div class="user-item">
      ${makeAvatar(u.user, u.avatar)}
      <div class="user-info">
        <div class="user-name" onclick="openProfile('${u.user}')" style="cursor:pointer">${u.user}</div>
        <div class="user-handle">@${u.user.toLowerCase()}</div>
      </div>
      ${u.friend
        ? `<button class="btn btn-outline btn-sm" onclick="removeFriend('${u.user}')">✓ Friends</button>`
        : `<button class="btn btn-primary btn-sm" onclick="addFriend('${u.user}')">+ Add</button>`}
    </div>`).join('');
}

async function loadFriends() {
  const friends = await api('/friends');
  const container = $('friends-list');
  if (!container) return;
  container.innerHTML = !friends || friends.length === 0 ? '' : friends.map(f => `
    <div class="story-item" onclick="openProfile('${f}')" style="cursor:pointer">
      <div class="avatar-story"><div class="avatar-story-inner" style="background:${avatarColor(f)};color:white">${initials(f)}</div></div>
      <div class="story-label">${f}</div>
    </div>`).join('');
}

// ── NOTIFICATIONS ─────────────────────────────────
async function loadNotifications() {
  const notifs = await api('/notifications');
  const container = $('notifs');
  if (!container) return;
  if (!notifs || notifs.length === 0) {
    container.innerHTML = `<div class="empty-state"><div class="empty-icon">🔔</div><div class="empty-title">All caught up!</div><div class="empty-text">No notifications yet.</div></div>`;
    return;
  }
  const icons = { like:'❤️', comment:'💬', friend:'👤', message:'✉️' };
  const bgClass = { like:'notif-like', comment:'notif-comment', friend:'notif-friend', message:'notif-message' };
  container.innerHTML = notifs.map(n => `
    <div class="notif-item">
      <div class="notif-icon ${bgClass[n.type]||'notif-like'}">${icons[n.type]||'🔔'}</div>
      <div>
        <div class="notif-text">${n.text}</div>
        <div class="notif-time">${timeAgo(n.time)}</div>
      </div>
    </div>`).join('');
}

async function updateNotifBadge() {
  const d = await api('/notif-count');
  const badge = $('notif-badge');
  if (!badge) return;
  if (d.count > 0) { badge.textContent = d.count; badge.style.display = 'flex'; }
  else badge.style.display = 'none';
}

// ── MESSAGES ──────────────────────────────────────
async function loadInbox() {
  const peers = await api('/inbox');
  const container = $('inbox-list');
  if (!container) return;
  if (!peers || peers.length === 0) {
    container.innerHTML = '<div class="text-muted text-sm" style="padding:16px">No conversations yet.</div>';
    return;
  }
  container.innerHTML = peers.map(p => `
    <div class="inbox-item" id="inbox-${p.user}" onclick="openChat('${p.user}')">
      ${makeAvatar(p.user, p.avatar)}
      <div class="inbox-info">
        <div class="inbox-name">${p.user}</div>
        <div class="inbox-preview">Tap to open</div>
      </div>
    </div>`).join('');
}

async function openChat(peer) {
  window._chatPeer = peer;
  const header = $('chat-header-name');
  const headerAvatar = $('chat-header-avatar');
  if (header) header.textContent = peer;
  if (headerAvatar) headerAvatar.innerHTML = makeAvatar(peer);

  document.querySelectorAll('.inbox-item').forEach(el => el.classList.remove('active'));
  const item = $('inbox-' + peer);
  if (item) item.classList.add('active');

  const msgs = await api('/messages', peer);
  const container = $('chat-messages');
  if (!container) return;

  if (!msgs || msgs.length === 0) {
    container.innerHTML = '<div class="empty-state"><div class="empty-icon">👋</div><div class="empty-title">Say hello!</div></div>';
  } else {
    // Group consecutive messages from same sender
    let html = '';
    let prevSender = null;
    msgs.forEach((m, i) => {
      const mine = m.from === currentUser;
      const senderChanged = m.from !== prevSender;
      const isLast = i === msgs.length - 1 || msgs[i+1].from !== m.from;

      if (senderChanged) {
        if (i > 0) html += '</div>';
        html += `<div class="msg-group ${mine ? 'mine' : 'theirs'}">`;
        if (!mine && senderChanged) html += `<div class="msg-sender-name">@${m.from}</div>`;
      }

      html += `<div class="msg-bubble ${mine ? 'msg-mine' : 'msg-theirs'}">${m.text}</div>`;

      if (isLast) html += `<div class="msg-time">${formatTime(m.time)}</div>`;
      prevSender = m.from;
    });
    if (msgs.length > 0) html += '</div>';
    container.innerHTML = html;
    container.scrollTop = container.scrollHeight;
  }

  const input = $('chat-input');
  if (input) input.focus();
}

async function sendMessage() {
  const peer = window._chatPeer;
  const input = $('chat-input');
  if (!peer) { toast('Select a conversation first'); return; }
  if (!input || !input.value.trim()) return;
  const r = await api('/send', peer + ',' + input.value.trim());
  if (r.error) { toast('❌ ' + r.error); return; }
  input.value = '';
  openChat(peer);
  loadInbox();
}

async function startNewChat() {
  const peer = $('new-chat-user') ? $('new-chat-user').value.trim() : '';
  if (!peer) { toast('Enter a username'); return; }
  closeModal('new-chat-modal');
  window._chatPeer = peer;
  const container = $('inbox-list');
  if (container && !$('inbox-' + peer)) {
    const existing = container.querySelector('.text-muted');
    if (existing) existing.remove();
    container.innerHTML = `
      <div class="inbox-item active" id="inbox-${peer}" onclick="openChat('${peer}')">
        ${makeAvatar(peer)}
        <div class="inbox-info"><div class="inbox-name">${peer}</div><div class="inbox-preview">New conversation</div></div>
      </div>` + container.innerHTML;
  }
  openChat(peer);
}

// ── PROFILE ───────────────────────────────────────
async function loadProfile(username) {
  const u = username || currentUser;
  const data = await api('/profile', u);
  if (data.error) { toast('User not found'); return; }

  if ($('profile-name')) $('profile-name').textContent = data.user;
  if ($('profile-handle')) $('profile-handle').textContent = '@' + data.user.toLowerCase();
  if ($('profile-bio')) $('profile-bio').textContent = data.bio || 'No bio yet.';
  if ($('profile-post-count')) $('profile-post-count').textContent = data.postCount || 0;
  if ($('profile-friends-count')) $('profile-friends-count').textContent = data.friendCount || 0;

  const avatarEl = $('profile-avatar');
  if (avatarEl) {
    if (data.avatar) {
      avatarEl.innerHTML = `<img src="${data.avatar}" alt="${data.user}"><div class="profile-avatar-edit">📷</div>`;
    } else {
      avatarEl.style.background = avatarColor(data.user);
      avatarEl.innerHTML = `${initials(data.user)}<div class="profile-avatar-edit">📷</div>`;
    }
    if (data.user === currentUser) {
      avatarEl.onclick = triggerAvatarUpload;
      avatarEl.title = 'Click to change photo';
    }
  }

  const friendBtn = $('friend-btn');
  const editBtn = $('edit-bio-btn');
  if (friendBtn) {
    if (data.user === currentUser) {
      friendBtn.style.display = 'none';
      if (editBtn) editBtn.style.display = 'inline-flex';
    } else {
      friendBtn.style.display = 'inline-flex';
      friendBtn.textContent = data.isFriend ? '✓ Friends' : '+ Add Friend';
      friendBtn.className = data.isFriend ? 'btn btn-outline btn-sm' : 'btn btn-primary btn-sm';
      friendBtn.onclick = () => { (data.isFriend ? removeFriend(data.user) : addFriend(data.user)).then(() => setTimeout(() => loadProfile(u), 500)); };
    }
  }

  if ($('profile-posts')) renderPosts(data.posts || [], $('profile-posts'));
}

async function updateBio() {
  const bio = $('bio-input') ? $('bio-input').value.trim() : '';
  await api('/update-bio', bio);
  toast('✅ Bio updated!');
  closeModal('bio-modal');
  loadProfile();
}

function openProfile(username) {
  window.location.href = 'profile.html?user=' + encodeURIComponent(username);
}

// ── MODALS ────────────────────────────────────────
function openModal(id) { const el = $(id); if (el) el.classList.add('open'); }
function closeModal(id) { const el = $(id); if (el) el.classList.remove('open'); }

// ── SIDEBAR ───────────────────────────────────────
function buildSidebar() {
  if ($('sidebar-name')) $('sidebar-name').textContent = currentUser;
  if ($('sidebar-handle')) $('sidebar-handle').textContent = '@' + currentUser.toLowerCase();
  if ($('compose-avatar')) {
    $('compose-avatar').style.background = currentAvatar ? 'none' : avatarColor(currentUser);
    $('compose-avatar').innerHTML = currentAvatar ? `<img src="${currentAvatar}" alt="${currentUser}">` : initials(currentUser);
  }
  if ($('my-story-avatar')) {
    $('my-story-avatar').style.background = currentAvatar ? 'none' : avatarColor(currentUser);
    $('my-story-avatar').innerHTML = currentAvatar ? `<img src="${currentAvatar}" alt="${currentUser}">` : initials(currentUser);
  }
  updateSidebarAvatar();
}

// ── PAGE INIT ─────────────────────────────────────
document.addEventListener('DOMContentLoaded', async () => {
  await loadCurrentUser();

  const page = document.body.dataset.page;

  if (!currentUser && page !== 'login') {
    window.location.href = 'login.html';
    return;
  }

  buildSidebar();

  document.querySelectorAll('.nav-item[data-page]').forEach(el => {
    if (el.dataset.page === page) el.classList.add('active');
  });

  updateNotifBadge();
  setInterval(updateNotifBadge, 6000);

  if (page === 'home') {
    loadPosts();
    loadFriends();
    loadUsers();
    setInterval(loadPosts, 5000);
  }
  if (page === 'notifications') {
    loadNotifications();
    setInterval(loadNotifications, 6000);
  }
  if (page === 'messages') {
    loadInbox();
    setInterval(() => { if (window._chatPeer) openChat(window._chatPeer); }, 3000);
  }
  if (page === 'profile') {
    const params = new URLSearchParams(window.location.search);
    loadProfile(params.get('user') || currentUser);
    loadUsers();
  }
});
