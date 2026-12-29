import { CalendarOutlined, MailOutlined } from "@ant-design/icons";
import { Menu, type GetProp, type MenuProps } from "antd";
import style from "./sidebar.module.scss";

type MenuItem = GetProp<MenuProps, "items">[number];

export default function SideBar() {
  const items: MenuItem[] = [
    {
      key: "1",
      icon: <MailOutlined />,
      label: "Navigation One",
    },
    {
      key: "2",
      icon: <CalendarOutlined />,
      label: "Navigation Two",
    },
  ];

  return (
    <div className={style.sideBar}>
      <h1>产品名</h1>
      <Menu
        defaultSelectedKeys={["1"]}
        defaultOpenKeys={["sub1"]}
        items={items}
      />
    </div>
  );
}
