#define MyAppName "Sync"
#define MyAppPublisher "DentalRay, Inc."
#define MyAppURL "https://www.getdentalray.com/"
#define MyAppExeName "Sync.exe"
#define MyInstallerName "DentalRay-Sync"
#define MyAppVersionFull GetVersionNumbersString('target\Sync\' + MyAppExeName)
#define MyAppVersion Copy(MyAppVersionFull, 1, RPos(".", MyAppVersionFull) - 1)

[Setup]
AppId={{50CF626B-EFB1-4E44-AF30-DA4118A7AB67}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppVerName={#MyAppName}
AppPublisher={#MyAppPublisher}
AppPublisherURL={#MyAppURL}
AppSupportURL={#MyAppURL}
AppUpdatesURL={#MyAppURL}
DefaultDirName=C:\DentalRay\{#MyAppName}
ArchitecturesInstallIn64BitMode=x64
DisableProgramGroupPage=yes
PrivilegesRequired=admin
OutputDir=target\
OutputBaseFilename={#MyInstallerName}-{#MyAppVersion}
SetupIconFile=assets\favicon.ico
UninstallDisplayIcon=assets\favicon.ico
Compression=lzma
SolidCompression=yes
WizardStyle=modern
SetupLogging=yes
UsePreviousAppDir=yes

[Code]
var
  // Main
  mainOptionsPage: TWizardPage;
  licenseKey_Label: TNewStaticText;
  licenseKey_Textbox: TNewEdit;
  watchDir_Label: TNewStaticText;
  watchDir_Path: TNewEdit;
  watchDir_PathButton: TNewButton;
  startDate_Label: TNewStaticText;
  startDate_Textbox: TNewEdit;
  advancedOptions_Checkbox: TNewCheckBox;
  
  // Advanced options
  advancedOptionsPage: TWizardPage;
  ignoreSingleSliceDicom_Checkbox: TNewCheckBox;
  fileWatcherEnabled_Checkbox: TNewCheckBox;
  performScanDateCheck_Checkbox: TNewCheckBox;
  cleanWatchDirectory_Checkbox: TNewCheckBox;
  wdCleanupStart_Label: TNewStaticText;
  wdCleanupStart_Textbox: TNewEdit;
  aggregatorDelay_Label: TNewStaticText;
  aggregatorDelay_Textbox: TNewEdit;
  serialProcessingEnabled_Checkbox: TNewCheckBox;
  maxParallelStudies_Label: TNewStaticText;
  maxParallelStudies_Textbox: TNewEdit;

procedure clickWatchDirPath(Sender: TObject);
var
  newPath: String;
  success: Boolean;
begin
  success := BrowseForFolder('Select scan storage folder', newPath, False);
  if success then
    watchDir_Path.Text := newPath;
end;

procedure clickCleanupCheckbox(Sender: TObject);
begin
  wdCleanupStart_Textbox.Enabled := TNewCheckBox(Sender).Checked;
end;

procedure clickLimitUploadCheckbox(Sender: TObject);
begin
  maxParallelStudies_Textbox.Enabled := TNewCheckBox(Sender).Checked;
end;

procedure InitializeWizard;
var
  currentDate: string;

  // Command line
  i: integer;
  commandLineCount, commandLineSeparatorIndex: integer;
  commandLineRaw, commandLineParameter, commandLineParameterValue: string;

  // INI
  iniFilename: string;
  licenseKey: string;
  watchDir: string;
  scanStartDate: string;
  ignoreSingleSliceDicom: bool;
  fileWatcherEnabled: bool;
  performScanDateCheck: bool;
  cleanWatchDirectory: bool;
  aggregatorDelay: integer;
  wdCleanupStart: integer;
  serialProcessingEnabled: bool;
  maxParallelStudies: integer;

begin
  currentDate := GetDateTimeString('yyyy-mm-dd', '-', '-');
  iniFilename := ExpandConstant('{src}\Sync.ini')
  
  // Pre-instal INI value read and default values
  licenseKey := GetIniString('Sync', 'licenseKey', '', iniFilename);
  watchDir := GetIniString('Sync', 'watchDir', 'C:\', iniFilename);
  scanStartDate := GetIniString('Sync', 'scanStartDate', currentDate, iniFilename);
  ignoreSingleSliceDicom := GetIniBool('Sync', 'ignoreSingleSliceDicom', False, iniFilename);
  fileWatcherEnabled := GetIniBool('Sync', 'fileWatcherEnabled', True, iniFilename);
  performScanDateCheck := GetIniBool('Sync', 'performScanDateCheck', True, iniFilename);
  cleanWatchDirectory := GetIniBool('Sync', 'cleanWatchDirectory', False, iniFilename);
  wdCleanupStart := GetIniInt('Sync', 'wdCleanupStart', 7, 4, 14, iniFilename);
  aggregatorDelay := GetIniInt('Sync','aggregatorDelay', 15, 5, 3600, iniFilename);
  serialProcessingEnabled := GetIniBool('Sync', 'serialProcessingEnabled', False, iniFilename);
  maxParallelStudies := GetIniInt('Sync', 'maxParallelStudies', 1, 1, 100, iniFilename);

  // Parse through the command line arguments
  commandLineCount := ParamCount();
  for i := 1 to commandLineCount do begin
      commandLineRaw := ParamStr(i);
      commandLineSeparatorIndex := Pos('=', commandLineRaw);
      if commandLineSeparatorIndex = 0 then
          case commandLineRaw of
            '/noDateCheck','/ndt': performScanDateCheck := False;
            '/uploadSingleFile','/usf': ignoreSingleSliceDicom := False;
          end
      else begin
          commandLineParameter := Copy(commandLineRaw, 0, commandLineSeparatorIndex - 1);
          commandLineParameterValue := Copy (commandLineRaw, commandLineSeparatorIndex + 1, Length(commandLineRaw));
          //MsgBox(Format('Key: %s'#13#10'Value: %s',[commandLineParameter,commandLineParameterValue]),mbInformation,MB_OK);
          case commandLineParameter of
            '/watchDir','/wd': watchDir := commandLineParameterValue;
            '/scanStartDate','/ssd': scanStartDate := commandLineParameterValue;
            '/licenseKey','/lk','/key': licenseKey := commandLineParameterValue;
          end; 
      end;
  end;

  // Main options page
  mainOptionsPage := CreateCustomPage(
    wpWelcome,
    'Enter your DentalRay Sync license key and select upload options',
    'The license key can be found in your DentalRay customer dashboard (Account Settings -> License Keys)'
  );
  licenseKey_Label := TNewStaticText.Create(mainOptionsPage);
  licenseKey_Label.Caption := 'License Key:'
  licenseKey_Label.Width := mainOptionsPage.SurfaceWidth div 2;
  licenseKey_Label.AutoSize := True;
  licenseKey_Label.Parent := mainOptionsPage.Surface;

  licenseKey_Textbox := TNewEdit.Create(mainOptionsPage);
  licenseKey_Textbox.Top := licenseKey_Label.Top + licenseKey_Label.Height + ScaleY(2);
  licenseKey_Textbox.Width := mainOptionsPage.SurfaceWidth - ScaleX(15);
  licenseKey_Textbox.Text := licenseKey;
  licenseKey_Textbox.Parent := mainOptionsPage.Surface;

  watchDir_Label := TNewStaticText.Create(mainOptionsPage);
  watchDir_Label.Top := licenseKey_Textbox.Top + licenseKey_Textbox.Height + ScaleY(15);
  watchDir_Label.Caption := 'Scan storage folder:'
  watchDir_Label.Width := mainOptionsPage.SurfaceWidth div 2;
  watchDir_Label.AutoSize := True;
  watchDir_Label.Parent := mainOptionsPage.Surface;

  watchDir_Path := TNewEdit.Create(mainOptionsPage);
  watchDir_Path.Top := watchDir_Label.Top + watchDir_Label.Height + ScaleY(2);
  watchDir_Path.Width := mainOptionsPage.SurfaceWidth - ScaleX(15);
  watchDir_Path.Text := watchDir;
  watchDir_Path.Parent := mainOptionsPage.Surface;

  watchDir_PathButton := TNewButton.Create(mainOptionsPage);
  watchDir_PathButton.Top := watchDir_Path.Top - ScaleY(1);
  watchDir_PathButton.Left := watchDir_Path.Left + watchDir_Path.Width + ScaleX(5);
  watchDir_PathButton.Caption := 'Browse';
  watchDir_PathButton.Width := WizardForm.CalculateButtonWidth([watchDir_PathButton.Caption]);
  watchDir_PathButton.Height := watchDir_Path.Height + ScaleY(2);
  watchDir_PathButton.OnClick := @clickWatchDirPath;
  watchDir_PathButton.Parent := mainOptionsPage.Surface;

  startDate_Label := TNewStaticText.Create(mainOptionsPage);
  startDate_Label.Top := watchDir_Path.Top + watchDir_Path.Height + ScaleY(15);
  startDate_Label.Width := mainOptionsPage.SurfaceWidth div 2;
  startDate_Label.Caption := 'Starting date (yyyy-mm-dd):'
  startDate_Label.AutoSize := True;
  startDate_Label.Parent := mainOptionsPage.Surface;

  startDate_Textbox := TNewEdit.Create(mainOptionsPage);
  startDate_Textbox.Top := startDate_Label.Top + startDate_Label.Height + ScaleY(2);
  startDate_Textbox.Width := mainOptionsPage.SurfaceWidth - ScaleX(15);
  startDate_Textbox.Text := scanStartDate;
  startDate_Textbox.Parent := mainOptionsPage.Surface;

  advancedOptions_Checkbox := TNewCheckBox.Create(mainOptionsPage);
  advancedOptions_Checkbox.Top := startDate_Textbox.Top + startDate_Textbox.Height + ScaleY(120);
  advancedOptions_Checkbox.Width := mainOptionsPage.SurfaceWidth div 2;
  advancedOptions_Checkbox.Height := ScaleY(17);
  advancedOptions_Checkbox.Caption := 'Advanced Options';
  advancedOptions_Checkbox.Checked := False;
  advancedOptions_Checkbox.Parent := mainOptionsPage.Surface;

  // Advanced options
  advancedOptionsPage := CreateCustomPage(mainOptionsPage.ID, '', '');

  ignoreSingleSliceDicom_Checkbox := TNewCheckBox.Create(advancedOptionsPage);
  ignoreSingleSliceDicom_Checkbox.Width := advancedOptionsPage.SurfaceWidth div 2;
  ignoreSingleSliceDicom_Checkbox.Height := ScaleY(17);
  ignoreSingleSliceDicom_Checkbox.Caption := 'Ignore single file scans';
  ignoreSingleSliceDicom_Checkbox.Checked := ignoreSingleSliceDicom;
  ignoreSingleSliceDicom_Checkbox.Parent := advancedOptionsPage.Surface;

  fileWatcherEnabled_Checkbox := TNewCheckBox.Create(advancedOptionsPage);
  fileWatcherEnabled_Checkbox.Top := ignoreSingleSliceDicom_Checkbox.Top + ignoreSingleSliceDicom_Checkbox.Height + ScaleY(2);
  fileWatcherEnabled_Checkbox.Width := advancedOptionsPage.SurfaceWidth div 2;
  fileWatcherEnabled_Checkbox.Height := ScaleY(17);
  fileWatcherEnabled_Checkbox.Caption := 'Enable event-based file watcher';
  fileWatcherEnabled_Checkbox.Checked := fileWatcherEnabled;
  fileWatcherEnabled_Checkbox.Parent := advancedOptionsPage.Surface;

  performScanDateCheck_Checkbox := TNewCheckBox.Create(advancedOptionsPage);
  performScanDateCheck_Checkbox.Top := fileWatcherEnabled_Checkbox.Top + fileWatcherEnabled_Checkbox.Height + ScaleY(2);
  performScanDateCheck_Checkbox.Width := advancedOptionsPage.SurfaceWidth div 2;
  performScanDateCheck_Checkbox.Height := ScaleY(17);
  performScanDateCheck_Checkbox.Caption := 'Perform scan date check';
  performScanDateCheck_Checkbox.Checked := performScanDateCheck;
  performScanDateCheck_Checkbox.Parent := advancedOptionsPage.Surface;

  cleanWatchDirectory_Checkbox := TNewCheckBox.Create(advancedOptionsPage);
  cleanWatchDirectory_Checkbox.Top := performScanDateCheck_Checkbox.Top + performScanDateCheck_Checkbox.Height + ScaleY(2);
  cleanWatchDirectory_Checkbox.Width := advancedOptionsPage.SurfaceWidth div 2;
  cleanWatchDirectory_Checkbox.Height := ScaleY(17);
  cleanWatchDirectory_Checkbox.Caption := 'Clean watch directory';
  cleanWatchDirectory_Checkbox.Checked := cleanWatchDirectory;
  cleanWatchDirectory_Checkbox.Parent := advancedOptionsPage.Surface;
  cleanWatchDirectory_Checkbox.OnClick := @clickCleanupCheckbox;

  wdCleanupStart_Label:= TNewStaticText.Create(advancedOptionsPage);
  wdCleanupStart_Label.Top := cleanWatchDirectory_Checkbox.Top + cleanWatchDirectory_Checkbox.Height + ScaleY(15);
  wdCleanupStart_Label.Caption := 'Delete scans after (days):';
  wdCleanupStart_Label.AutoSize := True;
  wdCleanupStart_Label.Parent := advancedOptionsPage.Surface;

  wdCleanupStart_Textbox := TNewEdit.Create(advancedOptionsPage);
  wdCleanupStart_Textbox.Top := wdCleanupStart_Label.Top + wdCleanupStart_Label.Height + ScaleY(2);
  wdCleanupStart_Textbox.Width := advancedOptionsPage.SurfaceWidth - ScaleX(15);
  wdCleanupStart_Textbox.Text := IntToStr(wdCleanupStart);
  wdCleanupStart_Textbox.Parent := advancedOptionsPage.Surface;
  wdCleanupStart_Textbox.Enabled := cleanWatchDirectory;

  aggregatorDelay_Label:= TNewStaticText.Create(advancedOptionsPage);
  aggregatorDelay_Label.Top := wdCleanupStart_Textbox.Top + wdCleanupStart_Textbox.Height + ScaleY(5);
  aggregatorDelay_Label.Caption := 'Aggregator delay (seconds):';
  aggregatorDelay_Label.AutoSize := True;
  aggregatorDelay_Label.Parent := advancedOptionsPage.Surface;

  aggregatorDelay_Textbox := TNewEdit.Create(advancedOptionsPage);
  aggregatorDelay_Textbox.Top := aggregatorDelay_Label.Top + aggregatorDelay_Label.Height + ScaleY(2);
  aggregatorDelay_Textbox.Width := advancedOptionsPage.SurfaceWidth - ScaleX(15);
  aggregatorDelay_Textbox.Text := IntToStr(aggregatorDelay);
  aggregatorDelay_Textbox.Parent := advancedOptionsPage.Surface;

  serialProcessingEnabled_Checkbox := TNewCheckBox.Create(advancedOptionsPage);
  serialProcessingEnabled_Checkbox.Top := aggregatorDelay_Textbox.Top + aggregatorDelay_Textbox.Height + ScaleY(10);
  serialProcessingEnabled_Checkbox.Width := advancedOptionsPage.SurfaceWidth div 2;
  serialProcessingEnabled_Checkbox.Height := ScaleY(17);
  serialProcessingEnabled_Checkbox.Caption := 'Enable serial processing';
  serialProcessingEnabled_Checkbox.Checked := serialProcessingEnabled;
  serialProcessingEnabled_Checkbox.Parent := advancedOptionsPage.Surface;
  serialProcessingEnabled_Checkbox.OnClick := @clickLimitUploadCheckbox;
 

  maxParallelStudies_Label := TNewStaticText.Create(advancedOptionsPage);
  maxParallelStudies_Label.Top := serialProcessingEnabled_Checkbox.Top + serialProcessingEnabled_Checkbox.Height + ScaleY(15);
  maxParallelStudies_Label.Caption := 'Max parallel studies:';
  maxParallelStudies_Label.AutoSize := True;
  maxParallelStudies_Label.Parent := advancedOptionsPage.Surface;

  maxParallelStudies_Textbox := TNewEdit.Create(advancedOptionsPage);
  maxParallelStudies_Textbox.Top := maxParallelStudies_Label.Top + maxParallelStudies_Label.Height + ScaleY(2);
  maxParallelStudies_Textbox.Width := advancedOptionsPage.SurfaceWidth - ScaleX(15);
  maxParallelStudies_Textbox.Text := IntToStr(maxParallelStudies);
  maxParallelStudies_Textbox.Parent := advancedOptionsPage.Surface;
  maxParallelStudies_Textbox.Enabled := serialProcessingEnabled;
end;

function BoolToStr(const boolValue: Boolean): String;
begin
  if boolValue then
    result := 'True'
  else
    result := 'False';
end;

procedure CurStepChanged(CurStep: TSetupStep);
var
  iniFilename: string;
begin
  // After-install INI modification with new values
  if CurStep = ssPostInstall then
  begin
    iniFilename := ExpandConstant('{app}\Sync.ini');
    SetIniString('Sync', 'licenseKey', licenseKey_Textbox.Text , iniFilename);
    SetIniString('Sync', 'watchDir', watchDir_Path.Text, iniFilename);
    SetIniString('Sync', 'scanStartDate', startDate_Textbox.Text, iniFilename);

    SetIniString('Sync', 'ignoreSingleSliceDicom', BoolToStr(ignoreSingleSliceDicom_Checkbox.Checked), iniFilename);
    SetIniString('Sync', 'fileWatcherEnabled', BoolToStr(fileWatcherEnabled_Checkbox.Checked), iniFilename);
    SetIniString('Sync', 'performScanDateCheck', BoolToStr(performScanDateCheck_Checkbox.Checked), iniFilename);
    SetIniString('Sync', 'cleanWatchDirectory', BoolToStr(cleanWatchDirectory_Checkbox.Checked), iniFilename);
    SetIniString('Sync', 'aggregatorDelay', aggregatorDelay_Textbox.Text, iniFilename);
    SetIniString('Sync', 'serialProcessingEnabled', BoolToStr(serialProcessingEnabled_Checkbox.Checked), iniFilename);
    SetIniString('Sync', 'maxParallelStudies', maxParallelStudies_Textbox.Text, iniFilename);
    SetIniString('Sync', 'wdCleanupStart', wdCleanupStart_Textbox.Text, iniFilename);
  end;
end;

function ShouldSkipPage(PageID: Integer): Boolean;
begin
  // Skip Advanced options page if corresponding checkbox is not ticked
  if (PageID = advancedOptionsPage.ID) and (advancedOptions_Checkbox.Checked = False) then
    Result := True
  else
    Result := False;
end;

procedure UnregisterService();
var
  filename: string;
  parameters: string;
  execResult: bool;
  execResultCode: integer;
begin
  filename := ExpandConstant('{app}\{#MyAppExeName}');
  parameters := '--WinRun4J:UnregisterService';
  execResult := Exec(
    filename,
    parameters,
    '',
    SW_HIDE,
    ewWaitUntilTerminated,
    execResultCode
  );
end;

// Uninstall section
procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
var
  cmdParamExists: bool;
  dialogWindowResult: integer;
begin
  if CurUninstallStep = usUninstall then begin
    cmdParamExists := Pos('/keep-service', GetCmdTail()) > 0;
    if not cmdParamExists then begin
      if UninstallSilent() then UnregisterService()
      else begin
        dialogWindowResult := MsgBox(
          'Remove Sync Windows Service?',
          mbConfirmation,
          MB_YESNO
        );
        if dialogWindowResult = IDYES then
          UnregisterService();
      end;
    end;
  end;
end;

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Files]
Source: "target\Sync\Sync.ini"; DestDir: "{app}"; Flags: ignoreversion
Source: "target\Sync\{#MyAppExeName}"; DestDir: "{app}"; Flags:ignoreversion
Source: "target\Sync\*.jar"; DestDir: "{app}/libs"; Flags:ignoreversion
Source: "target\Sync\libs\*"; DestDir: "{app}/libs"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "target\Sync\assets\*"; DestDir: "{app}/assets"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "target\Sync\jre\*"; DestDir: "{app}/jre"; Flags: ignoreversion recursesubdirs createallsubdirs

[Run]
// Register Service after installation
Filename: "{app}\{#MyAppExeName}"; Parameters: "--WinRun4J:RegisterService"; Flags: runascurrentuser runhidden
// Run registered service if user chooses to Launch Sync after installation (it will default to yes)
Filename: "{cmd}"; Parameters: "/C net start Sync-Service"; Description: "Launch Service"; Flags: runascurrentuser postinstall runhidden

[UninstallRun]
; Stop Sync Service
Filename: "{cmd}"; Parameters: "/C net stop Sync-Service"; Flags: runhidden