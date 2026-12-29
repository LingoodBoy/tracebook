import { Outlet } from "react-router";
import SideBar from "./components/SideBar";
import style from "./style.module.scss";
import Header from "./components/Header";

export default function MainPage() {
  return (
    <div className={style.mainPage}>
      <SideBar></SideBar>
      <div className="style.mainContent">
        <Header></Header>
        <Outlet />
      </div>
    </div>
  );
}
