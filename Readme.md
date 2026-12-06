<h1 align="center">HomeworkChecker</h1>
<p align="center"">需要一个在班里大屏 <b>展示作业</b> 的软件?
<p align="center"">这款软件或许很适合你！</p>
</p>

<p align="center">
  <img src="./docs/pic/new-readme/title.png" alt="Lyrics-on-Panel Screenshot" width="700"/>
</p>


<p align="center">
    <img src="https://img.shields.io/badge/许可证-Apache_licence_2.0-green.svg" alt="badge-license"/>
    <img src="https://img.shields.io/badge/受支持平台-Windows %20%7C%20Debian%20%7C%20Ubuntu-brightgreen?" alt="Distro support"/>
</p>

## 他能做什么？

### 记录今天的作业
老师或者课代表可以 **利用课间时间** 将作业敲上去，以便随时查看

<img src="./docs/pic/new-readme/typing.png" alt="Lyrics-on-Panel Screenshot" width="700"/>

### 创建提醒卡片

班里有**重要通知**？使用 **警示卡片** 一次性搞定！  

<img src="./docs/pic/new-readme/cardEditing.png" alt="Lyrics-on-Panel Screenshot" width="700"/>

### 
通知内容持续很久？那就创建 **常驻** 卡片吧！

<img src="./docs/pic/new-readme/card-hold.png" alt="Lyrics-on-Panel Screenshot" width="700"/>

### 每天刷新作业

无须手动清空，**每天都是新的开始**（周六、日除外）


<img src="./docs/pic/new-readme/homeworkNew.png" alt="Lyrics-on-Panel Screenshot" width="700"/>

### 历史作业查看
支持查看作业历史记录，无须担心作业内容丢失！

<img src="./docs/pic/new-readme/historalHomework.png" alt="" width="700"/>

### 设置 HomeworkChecker
定制你的 HomeworkChecker! 

<img src="./docs/pic/new-readme/settings.png" alt="" width="700"/>

## 他有哪些特性？

### 隐式保存
无须手动点击“保存”按钮，所有输入会自动保存到磁盘中！

### 单例模式
防止出现多个窗口，可有效避免冲突。

### 锁定与解锁
降低作业内容被误操作意外更改的概率。

### 数据库编辑器
在设置界面，可随时查看作业内容占用磁盘大小，可定向删除不需要的内容。

### 一键截屏
软件可一键截下今天的作业内容并复制到剪贴板，方便在校讯通、QQ上上传作业内容。

## 安装
1. 访问 [Github Release](https://github.com/XFTY/HomeworkChecker/releases/latest)

2. 下载适用于自己平台的安装包  
   - 如果您不知道自己的平台是什么，请下载带有 ```x64```、 ```.exe```后缀的文件
<img src="./docs/pic/new-readme/download.png" alt="" width="700"/> 

### 对于 Windows 用户
双击安装包，运行安装程序，按照程序指引一步步操作即可完成安装。

### 对于 Debian 极其衍生发行版用户
使用以下命令安装 
```bash 
sudo dpkg -i [package_name]
```
随后应该会出现在系统开始菜单中的【教育】分类中。

## 卸载

### 对于 Windows 用户：
1. 打开”控制面板“
2. 点击”卸载程序“
3. 找到 ```HomeworkChecker```
4. 点击 “卸载”
5. 根据卸载向导一步一步指引即可完成卸载。

### 对于 Debian 极其衍生发行版用户

使用以下命令卸载：
```bash
sudo apt remove homeworkchecker
```

## 贡献
感谢您为 HomeworkChecker 做出贡献！  
您可以参阅我们的 [贡献者指南](./docs/contributor/index.md) 获取更多信息


## 关于多语言
出于维护成本考量，从最新的 ```1.7.0-RC1``` 版本开始，仅支持 **简体中文、繁体中文、英语** ，如果您需要其他语言（如西班牙语、俄语、日语等），您仍然可以使用以下老版本
 - [1.4.2-Beta](https://github.com/XFTY/HomeworkChecker/releases#release-1.4.2) ：该版本是一个相对稳定的版本，该版本没有引入后来被删除的功能，同时也没有警示卡片功能。

 - [1.7.0-Beta 2](https://github.com/XFTY/HomeworkChecker/releases#release-1.7.0-beta2)：该版本引入了警示卡片功能，同时软件相对稳定，但该警示卡片功能为初版设计，存在一些影响体验的设计

注意：包括但不限于上述版本，所有老旧版本的 bug 目前均不会受理。  
如果您希望在新版本使用自己的语言，请发送 [issue](https://github.com/XFTY/HomeworkChecker/issues)！

---
HomeworkChecker  
版权所有：XFTY，保留一切权利  
项目基于Apache Licence 2.0许可协议开源。
