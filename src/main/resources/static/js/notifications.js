(function () {
    'use strict';

    const audio = new Audio('/audio/new_msg_received.mp3');
    audio.preload = 'auto';

    const chatRoot = document.getElementById('chatRoot');
    const activeChatPeer = chatRoot ? chatRoot.dataset.to : null;

    let audioUnlocked = false;
    let pendingNotification = null;
    let stompClient = null;
    let reconnectTimer = null;

    function removeUnlockListeners() {
        document.removeEventListener('pointerdown', unlockAudio);
        document.removeEventListener('keydown', unlockAudio);
        document.removeEventListener('touchstart', unlockAudio);
    }

    function unlockAudio() {
        if (audioUnlocked) {
            return;
        }
        // Браузеры блокируют звук до первого действия пользователя на странице.
        audio.muted = true;
        let playPromise;
        try {
            playPromise = audio.play();
        } catch (e) {
            audio.muted = false;
            return;
        }
        const finalize = () => {
            audio.pause();
            try {
                audio.currentTime = 0;
            } catch (e) {
                // метаданные ещё не загружены
            }
            audio.muted = false;
            audioUnlocked = true;
            removeUnlockListeners();
            if (pendingNotification) {
                pendingNotification = null;
                playSound();
            }
        };
        if (playPromise && typeof playPromise.then === 'function') {
            playPromise.then(finalize).catch(() => {
                audio.muted = false;
            });
        } else {
            finalize();
        }
    }

    function playSound() {
        try {
            audio.currentTime = 0;
        } catch (e) {
            // ничего страшного
        }
        let promise = null;
        try {
            promise = audio.play();
        } catch (e) {
            promise = null;
        }
        if (promise && typeof promise.then === 'function') {
            promise.then(() => {
                pendingNotification = null;
            }).catch((error) => {
                console.debug('Звук уведомления заблокирован браузером до взаимодействия со страницей', error);
            });
        } else if (promise) {
            pendingNotification = null;
        }
    }

    function getToastContainer() {
        let container = document.getElementById('toastContainer');
        if (!container) {
            container = document.createElement('div');
            container.id = 'toastContainer';
            container.className = 'toast-container';
            container.setAttribute('aria-live', 'polite');
            document.body.appendChild(container);
        }
        return container;
    }

    function showToast(message) {
        const container = getToastContainer();
        const link = document.createElement('a');
        link.className = 'toast-notification';
        link.href = '/chat/' + encodeURIComponent(message.from);

        const avatar = document.createElement('div');
        avatar.className = 'avatar avatar-sm';
        const img = document.createElement('img');
        img.src = message.userFilename
            ? '/img/' + encodeURIComponent(message.userFilename)
            : '/img/default.jpg';
        img.alt = '';
        avatar.appendChild(img);

        const body = document.createElement('div');
        body.className = 'toast-body';

        const title = document.createElement('div');
        title.className = 'toast-title';
        title.textContent = 'Новое сообщение от ' + message.from;

        const text = document.createElement('div');
        text.className = 'toast-text';
        text.textContent = message.text;

        body.append(title, text);
        link.append(avatar, body);
        container.prepend(link);

        while (container.children.length > 3) {
            container.lastElementChild.remove();
        }

        const hide = () => {
            link.classList.add('toast-hide');
            setTimeout(() => link.remove(), 220);
        };
        link.addEventListener('click', hide);
        setTimeout(hide, 6000);
    }

    function handleNotification(message) {
        if (activeChatPeer && activeChatPeer === message.from) {
            // Этот диалог уже открыт — сообщение появится прямо в переписке без звука.
            return;
        }
        pendingNotification = message;
        playSound();
        showToast(message);
    }

    function connect() {
        if (typeof SockJS === 'undefined' || typeof Stomp === 'undefined') {
            return;
        }
        const socket = new SockJS('/gs-guide-websocket');
        stompClient = Stomp.over(socket);
        stompClient.debug = null;
        stompClient.connect({}, function () {
            stompClient.subscribe('/user/queue/notifications', function (frame) {
                try {
                    handleNotification(JSON.parse(frame.body));
                } catch (e) {
                    console.error('Не удалось разобрать уведомление', e);
                }
            });
        }, function (error) {
            console.debug('Соединение уведомлений закрыто, переподключение...', error);
            scheduleReconnect();
        });
    }

    function scheduleReconnect() {
        if (reconnectTimer) {
            return;
        }
        reconnectTimer = setTimeout(function () {
            reconnectTimer = null;
            connect();
        }, 5000);
    }

    document.addEventListener('pointerdown', unlockAudio, {passive: true});
    document.addEventListener('keydown', unlockAudio);
    document.addEventListener('touchstart', unlockAudio, {passive: true});
    connect();

    window.addEventListener('beforeunload', function () {
        if (reconnectTimer) {
            clearTimeout(reconnectTimer);
        }
        if (stompClient) {
            try {
                stompClient.disconnect();
            } catch (e) {
                // уже отключён
            }
        }
    });
})();
