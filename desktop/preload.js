const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('wmt', {
  room: {
    connect: (code, clientId) => ipcRenderer.invoke('room:connect', { code, clientId }),
    send: (obj) => ipcRenderer.send('room:send', obj),
    sendRetained: (obj) => ipcRenderer.send('room:send', { __wmtRetain: true, obj }),
    sendRetainedMusic: (obj) => ipcRenderer.send('room:send', { __wmtRetainMusic: true, obj }),
    disconnect: () => ipcRenderer.send('room:disconnect'),
    onMessage: (cb) => ipcRenderer.on('room:message', (_e, msg) => cb(msg)),
    onStatus: (cb) => ipcRenderer.on('room:status', (_e, st) => cb(st))
  },
  library: {
    list: () => ipcRenderer.invoke('library:list'),
    add: () => ipcRenderer.invoke('library:add'),
    remove: (id) => ipcRenderer.invoke('library:remove', id),
    serve: (id) => ipcRenderer.invoke('library:serve', id)
  },
  pickSubtitle: () => ipcRenderer.invoke('dialog:subtitle'),
  pickVideoFile: () => ipcRenderer.invoke('dialog:video'),
  uploadFile: (service) => ipcRenderer.invoke('upload:file', service),
  uploadMusic: () => ipcRenderer.invoke('music:upload'),
  replaceMusic: () => ipcRenderer.invoke('music:replace'),
  onUploadProgress: (cb) => ipcRenderer.on('upload:progress', (_e, p) => cb(p)),
  notify: (title, body) => ipcRenderer.send('app:notify', { title, body }),
  openTelegram: (text) => ipcRenderer.invoke('app:openTelegram', text),
  copyText: (text) => ipcRenderer.invoke('app:copy', text),
  setPlaying: (playing) => ipcRenderer.send('room:playing', !!playing),
  mini: {
    toggle: () => ipcRenderer.send('mini:toggle'),
    onChanged: (cb) => ipcRenderer.on('mini:changed', (_e, on) => cb(on))
  },
  openExternal: (url) => ipcRenderer.invoke('app:openExternal', url),
  checkUpdate: () => ipcRenderer.invoke('app:checkUpdate'),
  downloadUpdate: (url) => ipcRenderer.invoke('app:downloadUpdate', url),
  onUpdateDownloaded: (cb) => ipcRenderer.on('update:downloaded', (_e, name) => cb(name)),
  getInfo: () => ipcRenderer.invoke('app:info')
});
