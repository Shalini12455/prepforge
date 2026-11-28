import * as Y from 'yjs'
import { applyAwarenessUpdate, encodeAwarenessUpdate, removeAwarenessStates } from 'y-protocols/awareness'

const UPDATE = 0
const AWARENESS = 1
const SNAPSHOT = 2

/**
 * Syncs a Yjs document through the Spring Boot WebSocket relay. Yjs is a CRDT,
 * so concurrent edits merge without conflicts and survive reconnects.
 */
export class RoomProvider {
  constructor({ url, token, doc, awareness, onStatus, WebSocketImpl }) {
    Object.assign(this, { url, token, doc, awareness, onStatus })
    this.Socket = WebSocketImpl || WebSocket
    this.synced = false
    this.closed = false
    this.attempts = 0

    this.onDocUpdate = (update, origin) => {
      if (origin !== this) this.send(UPDATE, update)
    }
    this.onAwareness = ({ added, updated, removed }, origin) => {
      if (origin !== this) this.send(AWARENESS, encodeAwarenessUpdate(awareness, [...added, ...updated, ...removed]))
    }
    doc.on('update', this.onDocUpdate)
    awareness.on('update', this.onAwareness)
    this.connect()
  }

  connect() {
    this.onStatus('connecting')
    const socket = new this.Socket(this.url)
    socket.binaryType = 'arraybuffer'
    this.socket = socket
    socket.onopen = () => socket.send(this.token)
    socket.onmessage = ({ data }) => (typeof data === 'string' ? this.onText(data) : this.onBinary(new Uint8Array(data)))
    socket.onclose = (event) => {
      this.synced = false
      const others = [...this.awareness.getStates().keys()].filter((id) => id !== this.doc.clientID)
      removeAwarenessStates(this.awareness, others, this)
      if (this.closed) return
      // Codes 4000+ are deliberate refusals from the server, so do not retry.
      if (event.code >= 4000) return this.onStatus('refused', event.reason)
      this.onStatus('reconnecting')
      this.timer = setTimeout(() => this.connect(), Math.min(15000, 1000 * 2 ** this.attempts++))
    }
  }

  onText(message) {
    if (message === 'ready') {
      this.synced = true
      this.attempts = 0
      // Send everything we have, including edits made while offline.
      this.send(UPDATE, Y.encodeStateAsUpdate(this.doc))
      this.sendPresence()
      this.onStatus('connected')
    } else if (message === 'peer-joined') {
      this.sendPresence()
    } else if (message === 'snapshot?') {
      this.send(SNAPSHOT, Y.encodeStateAsUpdate(this.doc))
    }
  }

  onBinary(message) {
    const body = message.subarray(1)
    if (message[0] === UPDATE) Y.applyUpdate(this.doc, body, this)
    else if (message[0] === AWARENESS) applyAwarenessUpdate(this.awareness, body, this)
  }

  sendPresence() {
    if (this.awareness.getLocalState()) {
      this.send(AWARENESS, encodeAwarenessUpdate(this.awareness, [this.doc.clientID]))
    }
  }

  send(type, payload) {
    if (!this.synced || this.socket.readyState !== 1) return
    const message = new Uint8Array(payload.length + 1)
    message[0] = type
    message.set(payload, 1)
    this.socket.send(message)
  }

  destroy() {
    removeAwarenessStates(this.awareness, [this.doc.clientID], 'leaving')
    this.closed = true
    clearTimeout(this.timer)
    this.doc.off('update', this.onDocUpdate)
    this.awareness.off('update', this.onAwareness)
    this.socket.close()
  }
}
