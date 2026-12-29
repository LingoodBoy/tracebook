import { Outlet } from "react-router";

export default function MainPage() {
  return (
    <div className="mainPage">
      <aside>侧边栏</aside>
      <Outlet />
    </div>
  );
}
