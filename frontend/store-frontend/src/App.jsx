import "./App.css";

const RIOT_LOGIN_URL =
  "https://playvalorant.com/en-gb/opt_in";

function App() {
  return (
    <div style={{ padding: "40px", fontFamily: "sans-serif" }}>
      <h1>Valorant Store</h1>

      <button
        onClick={() => {
          window.location.href = RIOT_LOGIN_URL;
        }}
        style={{
          marginTop: "20px",
          padding: "12px 20px",
          fontSize: "16px",
          cursor: "pointer",
        }}
      >
        Login with Riot
      </button>
    </div>
  );
}


export default App;
