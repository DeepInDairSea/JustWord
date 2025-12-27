// 自定义长按指令 v-long-press
export default {
  mounted(el, binding) {
    let timer = null
    const duration = binding.value?.duration || 500

    const start = (e) => {
      // 防止右键菜单
      if (e.button && e.button !== 0) return
      timer = setTimeout(() => {
        binding.value?.onLongPress?.()
      }, duration)
    }

    const cancel = () => {
      if (timer) {
        clearTimeout(timer)
        timer = null
      }
      binding.value?.onCancel?.()
    }

    // Mobile
    el.addEventListener('touchstart', start)
    el.addEventListener('touchend', cancel)
    el.addEventListener('touchcancel', cancel)
    // Desktop
    el.addEventListener('mousedown', start)
    el.addEventListener('mouseup', cancel)
    el.addEventListener('mouseleave', cancel)
  },
  beforeUnmount(el) {
    el.replaceWith(el.cloneNode(true)) // 取消所有监听
  }
}

