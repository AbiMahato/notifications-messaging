(function () {
    // Messaging client module: handles WS + REST polling for a single panel
    // Prefer WebSocket; fallback to polling; scope by (me, peer)
    const POLL_MS = 4000;          // REST polling interval when WS is down
    const RECONNECT_MS = 3000;     // Delay before trying WS reconnect

    // Single panel runtime state (WS client, connection flag, subscriptions, timer)
    const state = { stomp: null, connected: false, pollingId: null, msgSub: null, typingSub: null };

    // Get DOM elements for the single panel
    function getElements() {
        return {
            user: document.getElementById('user'),
            peer: document.getElementById('peer'),
            messages: document.getElementById('messages'),
            typing: document.getElementById('typing'),
            input: document.getElementById('input'),
            status: document.getElementById('status'),
        };
    }

    // Update WS/polling status badge text
    function updateConnectionStatusLabel(text) {
        const { status } = getElements();
        if (status) status.textContent = text;
    }

    // Send a chat message via REST; clear box; stop typing
    async function sendChatMessage() {
        const { user, peer, input } = getElements();
        const me = user.value.trim();
        const you = peer.value.trim();
        const content = input.value.trim();
        if (!me || !you || !content) return;
        await fetch('/api/messages', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ senderId: me, receiverId: you, content })
        });
        input.value = '';
        publishTypingState(false);
    }

    // Load the conversation (me <-> peer) via REST and render
    async function fetchAndRenderConversation() {
        const { user, peer, messages } = getElements();
        const me = user.value.trim();
        const you = peer.value.trim();
        if (!me || !you) return;
        const res = await fetch(`/api/messages/conversation?userA=${encodeURIComponent(me)}&userB=${encodeURIComponent(you)}`);
        const data = await res.json();
        messages.innerHTML = '';
        data.forEach(m => renderMessage(m, m.senderId === me));
    }

    // Render a single message bubble in the panel
    function renderMessage(message, isSelf) {
        const { messages } = getElements();
        const div = document.createElement('div');
        div.className = 'msg ' + (isSelf ? 'me' : 'them');
        const ts = new Date(message.createdAt || Date.now()).toLocaleTimeString();
        div.textContent = `[${ts}] ${message.senderId}: ${message.content}`;
        messages.appendChild(div);
        messages.scrollTop = messages.scrollHeight;
    }

    // Publish typing state over WS (true/false) for (me -> peer)
    function publishTypingState(typing) {
        const { user, peer } = getElements();
        const me = user.value.trim();
        const you = peer.value.trim();
        if (!me || !you) return;
        const client = state.stomp;
        if (client && client.connected) {
            client.send('/app/typing', {}, JSON.stringify({ senderId: me, receiverId: you, typing }));
        }
    }

    // Show typing hint only when (sender==peer && receiver==me)
    function renderTypingIndicator(senderId, receiverId, typing) {
        const { user, peer, typing: typingEl } = getElements();
        const me = user.value.trim();
        const you = peer.value.trim();
        if (senderId !== you || receiverId !== me) return;
        typingEl.textContent = typing ? `${senderId} is typing…` : '';
    }

    // Setup WS connection and lifecycle (connect, error, close, reconnect)
    function initializeWebSocket() {
        const socket = new SockJS('/ws');
        const client = Stomp.over(socket);
        client.debug = null;
        client.connect({}, () => {
            state.stomp = client;
            state.connected = true;
            stopPollingFallback();
            subscribeToTopics();
            fetchAndRenderConversation();
            updateConnectionStatusLabel('connected');
        }, () => {
            state.connected = false;
            unsubscribeFromTopics();
            startPollingFallback();
            updateConnectionStatusLabel('reconnecting');
            setTimeout(() => initializeWebSocket(), RECONNECT_MS);
        });
        socket.onclose = () => {
            state.connected = false;
            unsubscribeFromTopics();
            startPollingFallback();
            updateConnectionStatusLabel('disconnected');
            setTimeout(() => initializeWebSocket(), RECONNECT_MS);
        };
        socket.onerror = () => {
            state.connected = false;
            unsubscribeFromTopics();
            startPollingFallback();
            updateConnectionStatusLabel('error');
        };
    }

    // Subscribe to topics for the current user; filter by (me, peer)
    // Always unsubscribe/resubscribe to keep logic simple
    function subscribeToTopics() {
        const { user } = getElements();
        const me = user.value.trim();
        if (!me || !state.stomp || !state.stomp.connected) return;
        if (state.msgSub) { try { state.msgSub.unsubscribe(); } catch (e) {} state.msgSub = null; }
        if (state.typingSub) { try { state.typingSub.unsubscribe(); } catch (e) {} state.typingSub = null; }
        state.msgSub = state.stomp.subscribe('/topic/messages/' + me, (msg) => {
            const body = JSON.parse(msg.body);
            const { peer, user } = getElements();
            const you = peer.value.trim();
            const meNow = user.value.trim();
            if (!you || !meNow) return;
            const isForThisConversation =
                (body.senderId === meNow && body.receiverId === you) ||
                (body.senderId === you && body.receiverId === meNow);
            if (!isForThisConversation) return;
            renderMessage(body, body.senderId === meNow);
        });
        state.typingSub = state.stomp.subscribe('/topic/typing/' + me, (msg) => {
            const body = JSON.parse(msg.body);
            renderTypingIndicator(body.senderId, body.receiverId, body.typing);
        });
    }

    // Unsubscribe safely (called on WS errors/closes)
    function unsubscribeFromTopics() {
        if (state.msgSub) { try { state.msgSub.unsubscribe(); } catch (e) {} state.msgSub = null; }
        if (state.typingSub) { try { state.typingSub.unsubscribe(); } catch (e) {} state.typingSub = null; }
    }

    // Start REST polling fallback until WS is connected
    function startPollingFallback() {
        const { user, peer } = getElements();
        const me = user.value.trim();
        const you = peer.value.trim();
        if (!me || !you) return;
        stopPollingFallback();
        const tick = async () => {
            if (state.connected) { stopPollingFallback(); return; }
            await fetchAndRenderConversation();
        };
        state.pollingId = setInterval(tick, POLL_MS);
        updateConnectionStatusLabel('polling');
        tick();
    }

    // Stop REST polling for the panel
    function stopPollingFallback() {
        if (state.pollingId) {
            clearInterval(state.pollingId);
            state.pollingId = null;
        }
    }

    // Handle user/peer input changes: re-subscribe, reload, ensure fallback
    function handleIdentityChange() {
        subscribeToTopics();
        fetchAndRenderConversation();
        if (!state.connected) startPollingFallback();
        const { typing } = getElements();
        if (typing) typing.textContent = '';
    }

    // Attach UI events (focus/blur/input for typing; input changes for ids)
    function attachUiEventListeners() {
        const { input, user, peer } = getElements();
        input.addEventListener('focus', () => publishTypingState(true));
        input.addEventListener('blur', () => publishTypingState(false));
        input.addEventListener('input', () => publishTypingState(true));
        user.addEventListener('input', () => handleIdentityChange());
        peer.addEventListener('input', () => handleIdentityChange());
    }

    // Boot the client for the single panel
    function initClient() {
        updateConnectionStatusLabel('connecting');
        attachUiEventListeners();
        initializeWebSocket();
    }

    // Public API
    window.MessageClient = { initClient, sendChatMessage };
})();


