(() => {
  const connectButton = document.querySelector('[data-connect]');
  if (!connectButton) return;

  const disconnectButton = document.querySelector('[data-disconnect]');
  const scanRfidButton = document.querySelector('[data-scan-rfid]');
  const connectionLabel = document.querySelector('[data-connection-state]');
  const messageLabel = document.querySelector('[data-device-message]');
  const eventList = document.querySelector('[data-event-list]');
  const eventEmpty = document.querySelector('[data-event-empty]');
  const eventCount = document.querySelector('[data-event-count]');
  const enrollButtons = [...document.querySelectorAll('[data-enroll]')];
  const isEditRequest = document.body.dataset.hardwarePurpose === 'edit';
  const isPairRequest = document.body.dataset.hardwarePurpose === 'pair';
  const hardwareChallenge = document.body.dataset.hardwareChallenge;
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

  let port = null;
  let reader = null;
  let readTask = null;
  let receivedCount = 0;
  let pendingText = '';
  let isDisconnecting = false;
  let authorizationInProgress = false;
  let activeRequestController = null;
  let fingerprintPaired = document.body.dataset.fingerprintReady === 'true';
  let cardPaired = document.body.dataset.cardReady === 'true';
  let firmwareReady = false;
  let rfidScanInProgress = false;
  let enrollmentInProgress = false;
  let firmwareCheckTimeout;
  let firmwareHandshakeInterval;
  let rfidScanTimeout;
  let enrollmentTimeout;

  function updatePairingProgress() {
    const finger = document.querySelector('[data-pair-fingerprint]');
    const card = document.querySelector('[data-pair-card]');
    const save = document.querySelector('[data-save-pairing]');
    if (finger) finger.textContent = `Status: fingerprint ${fingerprintPaired ? 'enrolled' : 'not enrolled'}.`;
    if (card) card.textContent = `Status: RFID card ${cardPaired ? 'stored' : 'not stored'}.`;
    if (save) save.disabled = !(fingerprintPaired && cardPaired);
  }

  async function recordPairingFactor(factor, credential) {
    const controller = new AbortController();
    activeRequestController = controller;
    let response;
    try {
      response = await fetch('/profile/hardware/pair/record', {
        method: 'POST',
        credentials: 'same-origin',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
          [csrfHeader]: csrfToken
        },
        body: new URLSearchParams({ factor, credential, challenge: hardwareChallenge }),
        signal: controller.signal
      });
    } finally {
      if (activeRequestController === controller) activeRequestController = null;
    }
    if (!response.ok) {
      const problem = await response.json().catch(() => ({}));
      throw new Error(problem.detail || problem.message || 'The app did not save this scan. Reload the pairing page and try again.');
    }
    return response.json();
  }

  function setConnection(connected, label) {
    const canUseHardware = connected && firmwareReady;
    connectionLabel.textContent = label;
    connectionLabel.classList.toggle('is-connected', connected);
    connectionLabel.classList.toggle('is-error', label.toLowerCase().includes('wrong'));
    connectButton.disabled = connected;
    disconnectButton.disabled = !connected;
    if (scanRfidButton) scanRfidButton.disabled = !canUseHardware || rfidScanInProgress || (isPairRequest && cardPaired);
    enrollButtons.forEach((button) => {
      button.disabled = !canUseHardware || enrollmentInProgress || (isPairRequest && !cardPaired) || fingerprintPaired;
    });
  }

  function addEvent(message, kind = 'info') {
    eventEmpty?.remove();
    const item = document.createElement('li');
    item.className = `hardware-event hardware-event--${kind}`;
    const time = document.createElement('time');
    time.dateTime = new Date().toISOString();
    time.textContent = new Intl.DateTimeFormat(undefined, { hour: '2-digit', minute: '2-digit', second: '2-digit' }).format(new Date());
    const text = document.createElement('span');
    text.textContent = message;
    item.append(time, text);
    eventList.prepend(item);
    receivedCount += 1;
    eventCount.textContent = `${receivedCount} ${receivedCount === 1 ? 'message' : 'messages'}`;
    while (eventList.children.length > 40) eventList.lastElementChild.remove();
  }

  async function authorizeProfileEdit(factor, credential) {
    if (!isEditRequest || !firmwareReady || authorizationInProgress) return;
    authorizationInProgress = true;
    messageLabel.textContent = 'Hardware scan received. Checking the temporary profile-edit permission…';
    const controller = new AbortController();
    activeRequestController = controller;
    try {
      const response = await fetch('/profile/hardware/authorize', {
        method: 'POST',
        credentials: 'same-origin',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
          [csrfHeader]: csrfToken
        },
        body: new URLSearchParams({ factor, credential, challenge: hardwareChallenge }),
        signal: controller.signal
      });
      if (!response.ok) {
        const problem = await response.json().catch(() => ({}));
        throw new Error(problem.detail || problem.message || 'The check expired or the app rejected the request. Start again from Edit profile.');
      }
      const result = await response.json();
      if (!result.authorized || !result.redirectUrl) throw new Error('The app did not authorize the edit.');
      addEvent('The demo check passed. Opening the profile editor; the temporary access lasts 15 minutes.', 'success');
      window.location.assign(result.redirectUrl);
    } catch (error) {
      authorizationInProgress = false;
      if (!isDisconnecting) {
        messageLabel.textContent = error.message;
        addEvent(error.message, 'warning');
      }
    } finally {
      if (activeRequestController === controller) activeRequestController = null;
    }
  }

  async function showDeviceLine(rawLine) {
    const line = rawLine.trim();
    if (!line) return;

    if (line.startsWith('FIRMWARE_ID:')) {
      firmwareReady = line === 'FIRMWARE_ID:BHARAT_ONEID_RC522_FINGERPRINT_V2';
      clearTimeout(firmwareCheckTimeout);
      clearInterval(firmwareHandshakeInterval);
      if (firmwareReady) {
        setConnection(true, 'Connected by USB');
        messageLabel.textContent = 'Correct combined RC522 + fingerprint firmware found.';
        addEvent('Compatible combined firmware confirmed.', 'success');
      } else {
        setConnection(true, 'Connected, wrong sketch');
        messageLabel.textContent = 'Wrong sketch for OneID. Upload hardware/esp32-fingerprint-rfid-demo/esp32-fingerprint-rfid-demo.ino, then reconnect.';
        addEvent(`Incompatible firmware: ${line}`, 'warning');
      }
    } else if (line.startsWith('CARD_PRESENT') || line.startsWith('RD_PRESENT') || line.includes('ID was discarded')) {
      firmwareReady = false;
      setConnection(true, 'Connected, wrong firmware');
      messageLabel.textContent = 'This sketch detects the tap but discards its ID. Upload the combined RC522 + fingerprint sketch.';
      addEvent('Card-presence-only firmware detected; this scan cannot be paired.', 'warning');
    } else if (line.startsWith('CARD_UID:')) {
      const uid = line.slice('CARD_UID:'.length).trim();
      rfidScanInProgress = false;
      clearTimeout(rfidScanTimeout);
      setConnection(true, 'Connected by USB');
      addEvent(`RFID card scanned (UID ending ${uid.slice(-4)}).`, 'neutral');
      if (isEditRequest) await authorizeProfileEdit('rfid', uid);
      if (isPairRequest) {
        try {
          const result = await recordPairingFactor('rfid', uid);
          cardPaired = true;
          if (Number.isInteger(result.fingerprintSlot)) {
            document.body.dataset.fingerprintSlot = String(result.fingerprintSlot);
            enrollButtons.forEach((button) => {
              button.dataset.enroll = String(result.fingerprintSlot);
              button.textContent = `Enroll fingerprint · slot ${result.fingerprintSlot}`;
            });
          }
          updatePairingProgress();
          setConnection(true, 'Connected by USB');
          document.querySelector('[data-pair-message]').textContent = 'Card saved for this pairing session. Now enroll the fingerprint, then save both to your OneID.';
          addEvent('Card UID digest recorded for this signed-in OneID pairing.', 'success');
        } catch (error) {
          messageLabel.textContent = error.message;
          addEvent(error.message, 'warning');
        }
      }
    } else if (line === 'RFID_SCAN_READY') {
      messageLabel.textContent = isPairRequest ? 'RFID reader ready. Tap the card you want to pair.' : 'RFID reader ready. Tap your paired card now.';
      addEvent('RC522 is ready for one card tap.', 'info');
    } else if (line.startsWith('FINGERPRINT_MATCH:')) {
      addEvent('Fingerprint matched locally. Checking whether that sensor slot is paired with your OneID.', 'success');
      await authorizeProfileEdit('fingerprint', line.slice('FINGERPRINT_MATCH:'.length).trim());
    } else if (line.startsWith('FINGERPRINT_NO_MATCH')) {
      addEvent('Fingerprint did not match a template stored in the sensor.', 'warning');
    } else if (line.startsWith('FINGERPRINT_ENROLLED')) {
      enrollmentInProgress = false;
      clearTimeout(enrollmentTimeout);
      setConnection(true, 'Connected by USB');
      addEvent('The sensor saved the fingerprint template in its local memory.', 'success');
      if (isPairRequest) {
        const slot = line.slice('FINGERPRINT_ENROLLED'.length).replace(/^[:\s]+/, '').trim();
        if (slot && slot === document.body.dataset.fingerprintSlot) {
          try {
            await recordPairingFactor('fingerprint', slot);
            fingerprintPaired = true;
            updatePairingProgress();
            setConnection(true, 'Connected by USB');
            document.querySelector('[data-pair-message]').textContent = 'Fingerprint recorded for this pairing session. Save pairing to attach the card and fingerprint to your OneID.';
            addEvent('Fingerprint enrollment recorded for this signed-in OneID pairing.', 'success');
          } catch (error) {
            messageLabel.textContent = error.message;
            addEvent(error.message, 'warning');
          }
        } else {
          messageLabel.textContent = 'The sensor reported a different slot. Enroll again using the slot shown on this page.';
        }
      }
    } else if (line.startsWith('RC522_NOT_FOUND') || line.startsWith('FINGERPRINT_SENSOR_NOT_FOUND')) {
      addEvent(line, 'warning');
      messageLabel.textContent = line;
    } else if (line.includes('Timed out waiting for a finger')
      || line.includes('Timed out waiting for finger removal')
      || line.includes('Fingerprint sensor reported a scan error')
      || line.includes('Could not process that scan')
      || line.includes('The two scans did not match')
      || line.includes('The sensor could not save the fingerprint')) {
      enrollmentInProgress = false;
      clearTimeout(enrollmentTimeout);
      setConnection(true, 'Connected by USB');
      messageLabel.textContent = `${line} Press Enroll fingerprint to try again.`;
      addEvent(line, 'warning');
    } else if (line === 'Timed out waiting for an RFID card.') {
      rfidScanInProgress = false;
      clearTimeout(rfidScanTimeout);
      setConnection(true, 'Connected by USB');
      messageLabel.textContent = 'No card was detected. Check the reader/wiring, then start the card scan again.';
      addEvent(line, 'warning');
    } else if (line === 'Hardware demo ready.') {
      addEvent('The ESP32 says its sensors are ready.', 'info');
    } else {
      // Serial text is untrusted device input; always render it as text, never HTML.
      addEvent(line.slice(0, 180), 'info');
    }
  }

  async function readSerial() {
    const decoder = new TextDecoder();
    try {
      while (port?.readable && !isDisconnecting) {
        reader = port.readable.getReader();
        try {
          while (!isDisconnecting) {
            const { value, done } = await reader.read();
            if (done) break;
            pendingText += decoder.decode(value, { stream: true });
            const lines = pendingText.split(/\r?\n/);
            pendingText = lines.pop() ?? '';
            for (const line of lines) await showDeviceLine(line);
          }
        } finally {
          reader.releaseLock();
          reader = null;
        }
      }
    } catch (error) {
      if (!isDisconnecting) {
        messageLabel.textContent = `Serial connection ended: ${error.message}`;
        addEvent('The USB serial connection ended. Check the cable and try connecting again.', 'warning');
      }
    }
  }

  async function disconnect() {
    const activePort = port;
    if (!activePort) return;
    isDisconnecting = true;
    clearTimeout(firmwareCheckTimeout);
    clearInterval(firmwareHandshakeInterval);
    clearTimeout(rfidScanTimeout);
    clearTimeout(enrollmentTimeout);
    rfidScanInProgress = false;
    enrollmentInProgress = false;
    activeRequestController?.abort();
    let closeError = null;
    try {
      if (reader) await reader.cancel().catch(() => {});
      if (readTask) await readTask;
      if (activePort.opened) await activePort.close();
    } catch (error) {
      closeError = error;
    } finally {
      reader = null;
      port = null;
      readTask = null;
      pendingText = '';
      isDisconnecting = false;
      setConnection(false, 'Not connected');
      firmwareReady = false;
      rfidScanInProgress = false;
      enrollmentInProgress = false;
      clearTimeout(firmwareCheckTimeout);
      clearInterval(firmwareHandshakeInterval);
      clearTimeout(rfidScanTimeout);
      clearTimeout(enrollmentTimeout);
      messageLabel.textContent = closeError
        ? `The browser stopped reading, but could not fully close the port: ${closeError.message}. You can still reconnect or unplug the USB cable.`
        : (isPairRequest ? 'Disconnected. Scans in this session are not yet linked until you press Save pairing.' : 'Disconnected. Your OneID profile was not changed.');
    }
  }

  connectButton.addEventListener('click', async () => {
    if (!('serial' in navigator)) {
      messageLabel.textContent = 'This browser does not support USB Serial. Try a recent desktop version of Chrome or Edge.';
      return;
    }
    try {
      port = await navigator.serial.requestPort();
      await port.open({ baudRate: 115200 });
      isDisconnecting = false;
      firmwareReady = false;
      setConnection(true, 'Checking firmware…');
      messageLabel.textContent = 'Connected. Checking that the OneID combined sketch is installed…';
      addEvent('USB serial connection opened.', 'info');
      readTask = readSerial();
      const sendVersionCheck = async () => {
        if (!port?.writable || firmwareReady || isDisconnecting) return;
        const writer = port.writable.getWriter();
        try { await writer.write(new TextEncoder().encode('V\n')); }
        finally { writer.releaseLock(); }
      };
      await sendVersionCheck();
      firmwareHandshakeInterval = setInterval(() => { sendVersionCheck().catch(() => {}); }, 500);
      firmwareCheckTimeout = setTimeout(() => {
        clearInterval(firmwareHandshakeInterval);
        if (!firmwareReady) messageLabel.textContent = 'No firmware reply received. Confirm the correct sketch was uploaded, close Arduino Serial Monitor, then reconnect. If the ESP32 restarted on connect, wait a few seconds and try again.';
      }, 8000);
    } catch (error) {
      if (reader) await reader.cancel().catch(() => {});
      if (readTask) await readTask.catch(() => {});
      if (port?.opened) await port.close().catch(() => {});
      port = null;
      reader = null;
      readTask = null;
      if (error.name !== 'NotFoundError') messageLabel.textContent = `Could not connect: ${error.message}`;
      setConnection(false, 'Not connected');
    }
  });

  disconnectButton.addEventListener('click', disconnect);

  scanRfidButton?.addEventListener('click', async () => {
    if (!port?.writable || !firmwareReady || rfidScanInProgress) return;
    try {
      rfidScanInProgress = true;
      setConnection(true, 'Connected by USB');
      const writer = port.writable.getWriter();
      try { await writer.write(new TextEncoder().encode('R\n')); }
      finally { writer.releaseLock(); }
      messageLabel.textContent = isPairRequest ? 'Starting the RFID scan. Tap the card you want to pair.' : 'Starting the RFID scan…';
      clearTimeout(rfidScanTimeout);
      rfidScanTimeout = setTimeout(async () => {
        if (!rfidScanInProgress) return;
        rfidScanInProgress = false;
        setConnection(true, 'Connected by USB');
        messageLabel.textContent = 'No card was reported. Check the tap and RC522 wiring, then scan again.';
        try {
          const cancelWriter = port?.writable?.getWriter();
          if (cancelWriter) { try { await cancelWriter.write(new TextEncoder().encode('C\n')); } finally { cancelWriter.releaseLock(); } }
        } catch (_) { /* The timeout message already gives the user a retry path. */ }
      }, 15000);
    } catch (error) {
      rfidScanInProgress = false;
      setConnection(true, 'Connected by USB');
      messageLabel.textContent = `Could not start the RFID scan: ${error.message}`;
    }
  });

  enrollButtons.forEach((button) => {
    button.addEventListener('click', async () => {
      if (!port?.writable || !firmwareReady || enrollmentInProgress || (isPairRequest && !cardPaired)) return;
      const slot = button.dataset.enroll;
      try {
        enrollmentInProgress = true;
        setConnection(true, 'Connected by USB');
        const writer = port.writable.getWriter();
        try {
          await writer.write(new TextEncoder().encode(`E ${slot}\n`));
        } finally {
          writer.releaseLock();
        }
        addEvent(`Fingerprint enrollment started for sensor slot ${slot}. Follow the sensor prompts.`, 'info');
        messageLabel.textContent = 'Enrollment started. Follow the sensor prompts and lift your finger when asked.';
        clearTimeout(enrollmentTimeout);
        enrollmentTimeout = setTimeout(() => {
          enrollmentInProgress = false;
          setConnection(true, 'Connected by USB');
          messageLabel.textContent = 'No enrollment result arrived. Check the sensor and retry enrollment.';
        }, 65000);
      } catch (error) {
        enrollmentInProgress = false;
        setConnection(true, 'Connected by USB');
        messageLabel.textContent = `Could not send the enrollment command: ${error.message}`;
      }
    });
  });

  if (!('serial' in navigator)) {
    connectButton.textContent = 'USB Serial not supported';
    connectButton.disabled = true;
    messageLabel.textContent = 'Try this page in a recent desktop version of Chrome or Edge.';
  }

  updatePairingProgress();
  navigator.serial?.addEventListener('disconnect', () => {
    if (port) disconnect();
  });
})();
