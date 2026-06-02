<template>
  <div id="app">
    <router-view />
  </div>
</template>

<script setup>
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}
#app {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  background-color: #f9fafb;
  min-height: 100vh;
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 0 20px rgba(0, 0, 0, 0.05); /* 可选，增加层次感 */
}
</style>
