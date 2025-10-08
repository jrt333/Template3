<template>
  <div class="home-page">
    <!-- 顶部导航 -->
    <app-head />

    <!-- Hero -->
    <section class="hero">
      <div class="hero-text">
        <span class="hero-badge">Welcome to Bag2Bag</span>
        <h1>Buy, Sell & <span>Exchange</span> with Ease</h1>
        <p>
          Share what you have, find what you need<br />
          Connect with people near you
        </p>
        <div class="hero-buttons">
          <button class="btn-primary" @click="handleStartSelling">Start Here</button>
          <button class="btn-secondary" @click="goLearnMore">Learn More</button>
        </div>
      </div>

      <div class="hero-image">
        <img src="@/assets/AmigosShapes.png" alt="hero-img" />
      </div>
    </section>
  </div>
</template>

<script>
import AppHead from "../common/AppHeader.vue";
import AppFoot from "../common/AppFoot.vue";
import {startGoogleOAuth} from "@/utils/googleAuth";

export default {
  name: "HomePage",
  components: { AppHead, AppFoot },
  data() {
    return {
      currentUser: null, // 响应式登录状态
    };
  },
  computed: {
    isAuthed() {
      return !!this.currentUser;
    },
  },
  methods: {

    startGoogleLogin() {
      if (this.startingOAuth) return
      this.drawer = false
      this.startingOAuth = true
      const back = (this.$route && this.$route.fullPath) ? this.$route.fullPath : '/index'
      startGoogleOAuth(back)
    },

    handleStartSelling() {
      if (this.isAuthed) {
        this.$router.push({ path: "/home" });
      } else {
        this.startGoogleLogin();
      }
    },

    goLearnMore() {
      this.$router.push({ path: "/about" });
    },
    syncUser() {
      try {
        const raw = localStorage.getItem("user");
        this.currentUser = raw ? JSON.parse(raw) : null;
      } catch (e) {
        this.currentUser = null;
      }
    },
  },
  mounted() {
    // 初始化
    this.syncUser();

    // 监听其他标签页 localStorage 变化
    window.addEventListener("storage", (e) => {
      if (e.key === "user") {
        this.syncUser();
      }
    });
  },
};
</script>

<style scoped>
/* Hero Section */
.hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 600px;
  padding: 100px;
  background: #f0f8ff;
}
.hero-text {
  flex: 1;
  max-width: 50%;
  z-index: 2;
}
.hero-badge {
  display: inline-block;
  background: #dbeafe;
  color: #2563eb;
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 18px;
  margin-bottom: 15px;
}
.hero-text h1 {
  font-size: 56px;
  margin-bottom: 20px;
  font-weight: bold;
}
.hero-text h1 span {
  color: #14b8a6;
}
.hero-text p {
  font-size: 20px;
  margin-bottom: 30px;
  line-height: 1.6;
}
.hero-buttons {
  display: flex;
  gap: 16px;
}
.btn-primary {
  background: #0c1240;
  color: white;
  padding: 14px 28px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 18px;
}
.btn-primary:hover {
  background: #14b8a6;
}
.btn-secondary {
  background: transparent;
  border: 2px solid #0c1240;
  color: #0c1240;
  padding: 14px 28px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 18px;
}
.btn-secondary:hover {
  background: #e0f2fe;
}
.hero-image {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
  position: relative;
}
.hero-image::before {
  content: "";
  position: absolute;
  width: 420px;
  height: 420px;
  border-radius: 50%;
  background: radial-gradient(circle, #e6f5ff 0%, #ffffff 80%);
  z-index: 1;
}
.hero-image img {
  max-width: 100%;
  height: auto;
  position: relative;
  z-index: 2;
}
@media (max-width: 768px) {
  .hero {
    flex-direction: column;
    text-align: center;
    padding: 20px;
    min-height: 500px;
  }
  .hero-text {
    max-width: 100%;
    margin-bottom: 20px;
  }
}
</style>


