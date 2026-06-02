import test from 'node:test'
import assert from 'node:assert/strict'
import { webcrypto } from 'node:crypto'

Object.defineProperty(globalThis, 'crypto', {
  value: webcrypto,
  configurable: true
})

const {
  createE2EEContext,
  importPartnerPublicKey,
  encryptText,
  decryptText,
  clearE2EEContext
} = await import('./crypto.js')

test('two peers derive a shared key and decrypt encrypted chat text', async () => {
  const alice = await createE2EEContext(42)
  const bob = await createE2EEContext(42)

  assert.equal(typeof alice.publicKey, 'string')
  assert.equal(typeof bob.publicKey, 'string')
  assert.notEqual(alice.publicKey, bob.publicKey)

  await importPartnerPublicKey(alice, bob.publicKey)
  await importPartnerPublicKey(bob, alice.publicKey)

  assert.equal(alice.ready, true)
  assert.equal(bob.ready, true)

  const plaintext = '你好，这是一条端到端加密消息'
  const envelope = await encryptText(alice, plaintext)

  assert.equal(envelope.type, 'TEXT_ENCRYPTED')
  assert.equal(envelope.sessionId, '42')
  assert.equal(envelope.encrypted, true)
  assert.equal(envelope.protocolVersion, 1)
  assert.ok(!envelope.ciphertext.includes(plaintext))

  const decrypted = await decryptText(bob, envelope)
  assert.equal(decrypted, plaintext)
})

test('decryptText rejects ciphertext when authenticated metadata is changed', async () => {
  const alice = await createE2EEContext('session-a')
  const bob = await createE2EEContext('session-a')

  await importPartnerPublicKey(alice, bob.publicKey)
  await importPartnerPublicKey(bob, alice.publicKey)

  const envelope = await encryptText(alice, 'metadata bound secret')

  await assert.rejects(
    () => decryptText(bob, { ...envelope, messageId: 'tampered-message-id' }),
    /decrypt/i
  )
})

test('clearE2EEContext removes usable key state', async () => {
  const alice = await createE2EEContext(7)
  const bob = await createE2EEContext(7)

  await importPartnerPublicKey(alice, bob.publicKey)
  clearE2EEContext(alice)

  assert.equal(alice.ready, false)
  await assert.rejects(() => encryptText(alice, 'after clear'), /not ready/i)
})
