const PROTOCOL_VERSION = 1
const CURVE = 'P-256'
const AES_LENGTH = 256
const IV_LENGTH_BYTES = 12

const textEncoder = new TextEncoder()
const textDecoder = new TextDecoder()

function getCrypto() {
  const cryptoImpl = globalThis.crypto
  if (!cryptoImpl?.subtle) {
    throw new Error('Web Crypto API is not available')
  }
  return cryptoImpl
}

function toSessionId(sessionId) {
  if (sessionId === null || sessionId === undefined || sessionId === '') {
    throw new Error('sessionId is required')
  }
  return String(sessionId)
}

function bytesToBase64(bytes) {
  if (typeof btoa === 'function') {
    let binary = ''
    for (const byte of bytes) {
      binary += String.fromCharCode(byte)
    }
    return btoa(binary)
  }
  return Buffer.from(bytes).toString('base64')
}

function base64ToBytes(value) {
  if (typeof atob === 'function') {
    const binary = atob(value)
    const bytes = new Uint8Array(binary.length)
    for (let index = 0; index < binary.length; index++) {
      bytes[index] = binary.charCodeAt(index)
    }
    return bytes
  }
  return new Uint8Array(Buffer.from(value, 'base64'))
}

function randomMessageId(cryptoImpl) {
  if (typeof cryptoImpl.randomUUID === 'function') {
    return cryptoImpl.randomUUID()
  }
  const bytes = new Uint8Array(16)
  cryptoImpl.getRandomValues(bytes)
  return bytesToBase64(bytes)
}

function buildAdditionalData({ sessionId, messageId, protocolVersion }) {
  return textEncoder.encode([
    `protocol=${protocolVersion}`,
    `session=${sessionId}`,
    'type=TEXT_ENCRYPTED',
    `message=${messageId}`
  ].join('\n'))
}

async function deriveAesKey(context, partnerPublicKey) {
  const cryptoImpl = getCrypto()
  const sharedBits = await cryptoImpl.subtle.deriveBits(
    { name: 'ECDH', public: partnerPublicKey },
    context.keyPair.privateKey,
    AES_LENGTH
  )
  const hkdfKey = await cryptoImpl.subtle.importKey('raw', sharedBits, 'HKDF', false, ['deriveKey'])
  return cryptoImpl.subtle.deriveKey(
    {
      name: 'HKDF',
      hash: 'SHA-256',
      salt: textEncoder.encode(`anonymous-chat-e2ee:${context.sessionId}:v${PROTOCOL_VERSION}`),
      info: textEncoder.encode('chat-message-key')
    },
    hkdfKey,
    { name: 'AES-GCM', length: AES_LENGTH },
    false,
    ['encrypt', 'decrypt']
  )
}

export async function createE2EEContext(sessionId) {
  const cryptoImpl = getCrypto()
  const normalizedSessionId = toSessionId(sessionId)
  const keyPair = await cryptoImpl.subtle.generateKey(
    { name: 'ECDH', namedCurve: CURVE },
    true,
    ['deriveBits']
  )
  const rawPublicKey = await cryptoImpl.subtle.exportKey('raw', keyPair.publicKey)

  return {
    sessionId: normalizedSessionId,
    protocolVersion: PROTOCOL_VERSION,
    keyPair,
    publicKey: bytesToBase64(new Uint8Array(rawPublicKey)),
    partnerPublicKey: null,
    aesKey: null,
    ready: false
  }
}

export async function importPartnerPublicKey(context, publicKey) {
  if (!context?.keyPair) {
    throw new Error('E2EE context is missing a local key pair')
  }
  const cryptoImpl = getCrypto()
  const partnerPublicKey = await cryptoImpl.subtle.importKey(
    'raw',
    base64ToBytes(publicKey),
    { name: 'ECDH', namedCurve: CURVE },
    false,
    []
  )

  context.partnerPublicKey = partnerPublicKey
  context.aesKey = await deriveAesKey(context, partnerPublicKey)
  context.ready = true
  return context
}

export async function encryptText(context, text) {
  if (!context?.ready || !context.aesKey) {
    throw new Error('E2EE context is not ready')
  }

  const cryptoImpl = getCrypto()
  const iv = new Uint8Array(IV_LENGTH_BYTES)
  cryptoImpl.getRandomValues(iv)
  const messageId = randomMessageId(cryptoImpl)
  const protocolVersion = context.protocolVersion || PROTOCOL_VERSION
  const sessionId = toSessionId(context.sessionId)
  const ciphertext = await cryptoImpl.subtle.encrypt(
    {
      name: 'AES-GCM',
      iv,
      additionalData: buildAdditionalData({ sessionId, messageId, protocolVersion })
    },
    context.aesKey,
    textEncoder.encode(text)
  )

  return {
    type: 'TEXT_ENCRYPTED',
    sessionId,
    encrypted: true,
    iv: bytesToBase64(iv),
    ciphertext: bytesToBase64(new Uint8Array(ciphertext)),
    messageId,
    timestamp: Date.now(),
    protocolVersion
  }
}

export async function decryptText(context, envelope) {
  if (!context?.ready || !context.aesKey) {
    throw new Error('E2EE context is not ready')
  }
  const sessionId = toSessionId(envelope?.sessionId)
  if (sessionId !== toSessionId(context.sessionId)) {
    throw new Error('Encrypted message session does not match current chat')
  }

  const protocolVersion = envelope.protocolVersion || PROTOCOL_VERSION
  try {
    const plaintext = await getCrypto().subtle.decrypt(
      {
        name: 'AES-GCM',
        iv: base64ToBytes(envelope.iv),
        additionalData: buildAdditionalData({
          sessionId,
          messageId: envelope.messageId,
          protocolVersion
        })
      },
      context.aesKey,
      base64ToBytes(envelope.ciphertext)
    )
    return textDecoder.decode(plaintext)
  } catch (error) {
    throw new Error('Failed to decrypt encrypted chat message')
  }
}

export function clearE2EEContext(context) {
  if (!context) return
  context.keyPair = null
  context.partnerPublicKey = null
  context.aesKey = null
  context.ready = false
}

export { PROTOCOL_VERSION }
