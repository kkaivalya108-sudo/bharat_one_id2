(() => {
  const root = document.body;
  const connect = document.querySelector('[data-signup-connect]');
  const disconnect = document.querySelector('[data-signup-disconnect]');
  const enroll = document.querySelector('[data-signup-enroll]');
  const storeCard = document.querySelector('[data-signup-store-card]');
  const submit = document.querySelector('[data-signup-submit]');
  const isHardwareDemo = document.body.dataset.hardwareMode === 'demo';
  if (!connect || !enroll || !storeCard || (!submit && !isHardwareDemo)) return;

  const challenge = root.dataset.signupChallenge;
  let slot = root.dataset.fingerprintSlot;
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;
  const fingerprintStatus = document.querySelector('[data-fingerprint-status]');
  const cardStatus = document.querySelector('[data-card-status]');
  const message = document.querySelector('[data-signup-message]');
  const connection = document.querySelector('[data-signup-connection]');
  const eventList = document.querySelector('[data-signup-events]');
  const cardUidLabel = document.querySelector('[data-card-uid]');
  const continueLink = document.querySelector('[data-hardware-continue]');
  let fingerprintReady = root.dataset.fingerprintReady === 'true';
  let cardReady = root.dataset.cardReady === 'true';
  let port;
  let reader;
  let readTask;
  let pending = '';
  let locking = false;
  let cardScanInProgress = false;
  let enrollmentInProgress = false;
  let connected = false;
  let firmwareReady = false;
  let cardScanTimeout;
  let firmwareCheckTimeout;
  let firmwareHandshakeInterval;
  let disconnecting = false;
  let activeRequestController = null;

  const updateReady = () => {
    fingerprintStatus.textContent = fingerprintReady ? `Fingerprint enrolled in sensor slot ${slot}.` : (isHardwareDemo && !cardReady ? 'Fingerprint: register a card first.' : `Fingerprint: waiting for enrollment in slot ${slot}.`);
    cardStatus.textContent = cardReady ? 'RFID card paired to this signup.' : 'RFID card: not stored yet.';
    if (submit) submit.disabled = !(fingerprintReady && cardReady);
    if (isHardwareDemo) {
      storeCard.disabled = !connected || !firmwareReady || cardReady || cardScanInProgress || enrollmentInProgress;
      enroll.disabled = !connected || !firmwareReady || !cardReady || fingerprintReady || enrollmentInProgress;
      if (continueLink) continueLink.hidden = !(fingerprintReady && cardReady);
    }
  };

  const showEvent = (text) => {
    const item = document.createElement('li');
    item.className = 'hardware-event';
    item.textContent = text;
    eventList.prepend(item);
    while (eventList.children.length > 12) eventList.lastElementChild.remove();
  };

  async function record(factor, credential) {
    const controller = new AbortController();
    activeRequestController = controller;
    let response;
    try {
      response = await fetch('/signup/hardware/record', {
        method: 'POST', credentials: 'same-origin',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', [csrfHeader]: csrfToken },
        body: new URLSearchParams({ challenge, factor, credential }),
        signal: controller.signal
      });
    } finally {
      if (activeRequestController === controller) activeRequestController = null;
    }
    if (!response.ok) {
      const problem = await response.json().catch(() => ({}));
      throw new Error(problem.detail || problem.message || (response.status === 409
        ? 'This card is already paired to another Bharat OneID. Use a different demo card.'
        : 'The app could not record that hardware step. Reload signup and try again.'));
    }
    return response.json();
  }

  async function processLine(line) {
    const text = line.trim();
    if (!text) return;
    if (text.startsWith('FIRMWARE_ID:')) {
      clearInterval(firmwareHandshakeInterval);
      clearTimeout(firmwareCheckTimeout);
      if (text === 'FIRMWARE_ID:BHARAT_ONEID_RC522_FINGERPRINT_V2') {
        firmwareReady = true;
        clearTimeout(firmwareCheckTimeout);
        updateReady();
        message.textContent = 'Correct combined RC522 + fingerprint firmware found. Start by enrolling the RFID card.';
        showEvent('Compatible combined firmware confirmed.');
      } else {
        firmwareReady = false;
        updateReady();
        message.textContent = 'This is a different reader sketch. Upload esp32-fingerprint-rfid-demo.ino for RC522 + fingerprint signup.';
        showEvent(`Wrong firmware detected: ${text}`);
      }
    } else if (text.startsWith('CARD_PRESENT') || text.startsWith('RD_PRESENT') || text.includes('ID was discarded')) {
      firmwareReady = false;
      updateReady();
      message.textContent = 'This sketch detects a tap but discards the card ID. Upload esp32-fingerprint-rfid-demo.ino, then reconnect.';
      showEvent('Card-present-only firmware detected; it cannot register a card to this OneID.');
    } else if (text.startsWith('FINGERPRINT_ENROLLED:')) {
      enrollmentInProgress = false;
      if (isHardwareDemo) updateReady();
      else { enroll.disabled = false; storeCard.disabled = false; }
      const enrolledSlot = text.slice('FINGERPRINT_ENROLLED:'.length).trim();
      if (enrolledSlot !== slot) {
        message.textContent = `The sensor enrolled slot ${enrolledSlot}, but this signup reserved slot ${slot}.`;
        return;
      }
      try {
        const result = await record('fingerprint', enrolledSlot);
        fingerprintReady = result.recorded;
        message.textContent = isHardwareDemo
          ? 'Fingerprint enrollment recorded. Both factors are ready; continue to signup.'
          : 'Fingerprint enrolled and recorded for this signup. Now press Store RFID card.';
        showEvent('Fingerprint template saved in the sensor; its slot was recorded for this OneID signup.');
        updateReady();
      } catch (error) {
        fingerprintReady = false;
        message.textContent = `The sensor enrolled the finger, but the website could not record it: ${error.message}`;
        showEvent(error.message);
        updateReady();
      }
    } else if (text.startsWith('CARD_UID:')) {
      if (!cardScanInProgress) return;
      const uid = text.slice('CARD_UID:'.length).trim();
      cardScanInProgress = false;
      clearTimeout(cardScanTimeout);
      if (isHardwareDemo) updateReady(); else storeCard.disabled = false;
      try {
        const result = await record('rfid', uid);
        cardReady = result.recorded;
        if (isHardwareDemo && Number.isInteger(result.fingerprintSlot)) {
          slot = String(result.fingerprintSlot);
          root.dataset.fingerprintSlot = slot;
        }
        if (cardUidLabel) cardUidLabel.textContent = `Card number received: ${uid}. Bharat OneID stores its one-way digest.`;
        message.textContent = isHardwareDemo
          ? 'Card saved for this signup session. Now enroll your fingerprint.'
          : 'RFID card paired. Its UID was saved as a one-way digest for this signup.';
        showEvent(`Card received: ${uid}. A digest is saved; the raw number is not stored.`);
        updateReady();
      } catch (error) {
        cardReady = false;
        message.textContent = error.message;
        showEvent(error.message);
        updateReady();
      }
    } else if (text.startsWith('FINGERPRINT_NO_MATCH')) {
      showEvent('That finger did not match a template in the sensor.');
    } else if (text.includes('Place the same finger') || text.includes('Lift your finger')) {
      message.textContent = text;
      showEvent(text);
    } else if (text.includes('Timed out waiting for a finger')
      || text.includes('Fingerprint sensor reported a scan error')
      || text.includes('Could not process that scan')
      || text.includes('The two scans did not match')
      || text.includes('The sensor could not save the fingerprint')) {
      enrollmentInProgress = false;
      if (isHardwareDemo) updateReady();
      else { enroll.disabled = false; storeCard.disabled = false; }
      message.textContent = `${text} Press Enroll my fingerprint to try again.`;
      showEvent(text);
    } else if (text.startsWith('FINGERPRINT_SENSOR_NOT_FOUND')) {
      message.textContent = 'The ESP32 could not find one of the sensors. Check the wiring and restart it.';
    } else if (text === 'RFID_SCAN_READY') {
      message.textContent = 'The RC522 is ready. Tap one card now.';
      showEvent('RC522 ready for a card tap.');
    } else if (text.startsWith('RC522_NOT_FOUND') || text.startsWith('FINGERPRINT_SENSOR_NOT_FOUND')) {
      message.textContent = text;
      showEvent(text);
    } else if (text.startsWith('RFID_SCAN_CANCELLED')) {
      showEvent('The RFID scan was cancelled.');
    } else if (text === 'Hardware demo ready.') {
      message.textContent = 'Hardware connected. Store the RFID card first, then enroll your fingerprint.';
    } else if (text.startsWith('Fingerprint enrollment') || text.startsWith('Place ') || text.startsWith('Lift ')) {
      message.textContent = text;
      showEvent(text);
    }
  }

  async function readLoop() {
    const decoder = new TextDecoder();
    try {
      while (port?.readable && connected && !disconnecting) {
        reader = port.readable.getReader();
        try {
          while (connected && !disconnecting) {
            const { value, done } = await reader.read();
            if (done) break;
            pending += decoder.decode(value, { stream: true });
            const lines = pending.split(/\r?\n/);
            pending = lines.pop() ?? '';
            for (const line of lines) {
              try { await processLine(line); }
              catch (error) {
                enrollmentInProgress = false;
                if (!disconnecting) {
                  enroll.disabled = false;
                  storeCard.disabled = false;
                  message.textContent = `Could not finish the hardware step: ${error.message}`;
                  showEvent(error.message);
                }
                updateReady();
              }
            }
          }
        } finally { reader.releaseLock(); reader = null; }
      }
    } catch (error) { if (!disconnecting) message.textContent = `Hardware connection stopped: ${error.message}`; }
  }

  connect.addEventListener('click', async () => {
    if (!('serial' in navigator)) {
      message.textContent = 'USB Serial is not available in this browser. Use a recent desktop Chrome or Edge browser.';
      return;
    }
    try {
      port = await navigator.serial.requestPort();
      await port.open({ baudRate: 115200 });
      connection.textContent = 'Connected by USB';
      connection.classList.add('is-connected');
      connect.disabled = true;
      if (disconnect) disconnect.disabled = false;
      connected = true;
      firmwareReady = false;
      if (isHardwareDemo) updateReady();
      else { enroll.disabled = false; storeCard.disabled = false; }
      message.textContent = isHardwareDemo
        ? 'Connected. Checking which sketch is on the ESP32…'
        : 'Connected. Choose Enroll my fingerprint, follow the sensor prompts, then tap your card.';
      readTask = readLoop();
      if (isHardwareDemo) {
        const sendVersionCheck = async () => {
          if (!port?.writable || firmwareReady || disconnecting) return;
          const writer = port.writable.getWriter();
          try { await writer.write(new TextEncoder().encode('V\n')); }
          finally { writer.releaseLock(); }
        };
        await sendVersionCheck();
        firmwareHandshakeInterval = setInterval(() => { sendVersionCheck().catch(() => {}); }, 500);
        firmwareCheckTimeout = setTimeout(() => {
          clearInterval(firmwareHandshakeInterval);
          if (!firmwareReady) {
            message.textContent = 'No firmware reply received. Confirm the correct sketch was uploaded, close Arduino Serial Monitor, then reconnect. If the ESP32 restarted on connect, wait a few seconds and try again.';
          }
        }, 8000);
      }
    } catch (error) {
      connected = false;
      firmwareReady = false;
      if (port?.opened) await port.close().catch(() => {});
      port = null;
      if (error.name !== 'NotFoundError') message.textContent = `Could not connect to the ESP32: ${error.message}`;
      connect.disabled = false;
      if (disconnect) disconnect.disabled = true;
      updateReady();
    }
  });

  async function disconnectPort() {
    const activePort = port;
    if (!activePort) return;
    disconnecting = true;
    connected = false;
    clearTimeout(firmwareCheckTimeout);
    clearInterval(firmwareHandshakeInterval);
    clearTimeout(cardScanTimeout);
    cardScanInProgress = false;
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
      port = null;
      reader = null;
      readTask = null;
      connected = false;
      firmwareReady = false;
      connection.textContent = 'Not connected';
      connection.classList.remove('is-connected');
      connect.disabled = false;
      if (disconnect) disconnect.disabled = true;
      updateReady();
      disconnecting = false;
      message.textContent = closeError
        ? `The browser stopped reading, but could not fully close the port: ${closeError.message}. You can reconnect or unplug the USB cable.`
        : 'Disconnected. Reconnect when ready; saved signup-session scans remain available.';
    }
  }

  disconnect?.addEventListener('click', disconnectPort);

  enroll.addEventListener('click', async () => {
    if (!port?.writable || locking || (isHardwareDemo && !firmwareReady)) return;
    if (isHardwareDemo && !cardReady) return;
    locking = true;
    try {
      const writer = port.writable.getWriter();
      try { await writer.write(new TextEncoder().encode(`E ${slot}\n`)); }
      finally { writer.releaseLock(); }
      enrollmentInProgress = true;
      if (isHardwareDemo) updateReady();
      else { enroll.disabled = true; storeCard.disabled = true; }
      message.textContent = 'Place the same finger on the sensor twice, following its prompts.';
    } catch (error) { message.textContent = `Could not start fingerprint enrollment: ${error.message}`; }
    finally { locking = false; }
  });

  storeCard.addEventListener('click', async () => {
    if (!port?.writable || locking || enrollmentInProgress || (isHardwareDemo && (!firmwareReady || fingerprintReady))) return;
    locking = true;
    storeCard.disabled = true;
    try {
      const writer = port.writable.getWriter();
      try { await writer.write(new TextEncoder().encode('R\n')); }
      finally { writer.releaseLock(); }
      cardScanInProgress = true;
      if (isHardwareDemo) updateReady();
      message.textContent = 'RFID reader is ready. Tap the card you want to pair with this OneID.';
      clearTimeout(cardScanTimeout);
      cardScanTimeout = setTimeout(async () => {
        if (!cardScanInProgress) return;
        cardScanInProgress = false;
        if (isHardwareDemo) updateReady(); else storeCard.disabled = false;
        message.textContent = 'No card was detected. Check the RC522 wiring, then press Store RFID card to try again.';
        try {
          const writer = port.writable.getWriter();
          try { await writer.write(new TextEncoder().encode('C\n')); }
          finally { writer.releaseLock(); }
        } catch (_) { /* The next scan can still be requested after reconnecting. */ }
      }, 15000);
    } catch (error) {
      cardScanInProgress = false;
      if (isHardwareDemo) updateReady(); else storeCard.disabled = false;
      message.textContent = `Could not start the RFID scan: ${error.message}`;
    } finally { locking = false; }
  });

  navigator.serial?.addEventListener('disconnect', () => {
    if (port) disconnectPort();
  });

  updateReady();
})();
